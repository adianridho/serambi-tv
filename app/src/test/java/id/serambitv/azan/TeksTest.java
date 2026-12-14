package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/** Ketiga berkas bahasa harus punya kunci dan isian %s/%d yang sama. */
public class TeksTest {
    @Test public void melayuLengkap() throws Exception { assertEquals(kunci("values"), kunci("values-ms")); }

    @Test public void inggrisLengkap() throws Exception { assertEquals(kunci("values"), kunci("values-en")); }

    static Map<String, List<String>> kunci(String dir) throws Exception {
        Element akar = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/" + dir + "/strings.xml")).getDocumentElement();
        Map<String, List<String>> hasil = new TreeMap<>();
        NodeList anak = akar.getChildNodes();
        for (int i = 0; i < anak.getLength(); i++) {
            if (anak.item(i).getNodeType() != Node.ELEMENT_NODE) continue;
            Element e = (Element) anak.item(i);
            String nama = e.getTagName() + "/" + e.getAttribute("name");
            NodeList butir = e.getElementsByTagName("item");
            if (e.getTagName().equals("string")) hasil.put(nama, isian(e.getTextContent()));
            for (int j = 0; j < butir.getLength(); j++) {
                Element b = (Element) butir.item(j);
                if (e.getTagName().equals("string-array")) hasil.put(nama + "/" + j, isian(b.getTextContent()));
                else if (b.getAttribute("quantity").equals("other")) hasil.put(nama, isian(b.getTextContent()));
            }
        }
        return hasil;
    }

    private static List<String> isian(String teks) {
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile("%(\\d+\\$)?[sd]").matcher(teks);
        while (m.find()) out.add(m.group());
        Collections.sort(out);
        return out;
    }
}
