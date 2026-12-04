package dev.yoner.boticaria;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Valida las reglas de accesibilidad, textos localizados y plurales directamente sobre los XML
 * de {@code src/main/res/} sin requerir Robolectric.
 */
public class AccessibilityLayoutsTest {

    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";
    private static final String TOOLS_NS = "http://schemas.android.com/tools";
    private static final String COLOR_BACKGROUND_ATTR = "?android:attr/colorBackground";
    private static final int MIN_HEADING_LAYOUTS = 7;

    /**
     * Identificadores de {@code ImageView} cuya {@code contentDescription} se asigna en Java
     * en tiempo de ejecución y por ello no declaran {@code importantForAccessibility="no"}.
     */
    private static final Set<String> DYNAMIC_IMAGE_DESCRIPTION_IDS = Collections.emptySet();

    @Test
    public void interactiveImagesAndIconButtonsDeclareContentDescription() throws Exception {
        List<File> layouts = listXmlFiles("src/main/res/layout");
        List<String> violations = new ArrayList<>();

        for (File layout : layouts) {
            Document doc = parseXml(layout);
            NodeList all = doc.getElementsByTagName("*");
            for (int i = 0; i < all.getLength(); i++) {
                Element el = (Element) all.item(i);
                String simpleTag = simpleTagName(el);
                boolean isImageButton = simpleTag.endsWith("ImageButton");
                boolean isFab = simpleTag.endsWith("FloatingActionButton");
                boolean isImageView = simpleTag.endsWith("ImageView");
                boolean isIconButton = simpleTag.endsWith("Button")
                        && el.getAttribute("style").contains("IconButton");

                boolean interactiveImage = isImageView
                        && ("true".equals(attr(el, ANDROID_NS, "clickable"))
                        || "true".equals(attr(el, ANDROID_NS, "focusable")));

                if (isImageButton || isFab || isIconButton || interactiveImage) {
                    String cd = attr(el, ANDROID_NS, "contentDescription");
                    if (cd.trim().isEmpty() && !ignoresLint(el, "ContentDescription")) {
                        violations.add(describeElement(layout, el)
                                + " requiere android:contentDescription o tools:ignore=\"ContentDescription\"");
                    }
                }
            }
        }

        assertTrue("Controles gráficos sin descripción accesible:\n" + joinLines(violations),
                violations.isEmpty());
    }

    @Test
    public void decorativeImageViewsAreNotImportantForAccessibility() throws Exception {
        List<File> layouts = listXmlFiles("src/main/res/layout");
        List<String> violations = new ArrayList<>();

        for (File layout : layouts) {
            Document doc = parseXml(layout);
            NodeList all = doc.getElementsByTagName("*");
            for (int i = 0; i < all.getLength(); i++) {
                Element el = (Element) all.item(i);
                if (!simpleTagName(el).endsWith("ImageView")) {
                    continue;
                }
                String cd = attr(el, ANDROID_NS, "contentDescription");
                if (!cd.trim().isEmpty()) {
                    continue;
                }
                String id = extractIdName(attr(el, ANDROID_NS, "id"));
                if (DYNAMIC_IMAGE_DESCRIPTION_IDS.contains(id)) {
                    continue;
                }
                String importance = attr(el, ANDROID_NS, "importantForAccessibility");
                if (!"no".equals(importance)) {
                    violations.add(describeElement(layout, el)
                            + " sin contentDescription debe tener android:importantForAccessibility=\"no\"");
                }
            }
        }

        assertTrue("ImageView sin contentDescription ni importantForAccessibility=\"no\":\n"
                + joinLines(violations), violations.isEmpty());
    }

    @Test
    public void layoutsHaveNoLiteralTextHintOrContentDescription() throws Exception {
        List<File> layouts = listXmlFiles("src/main/res/layout");
        List<String> violations = new ArrayList<>();
        List<String> attributes = Arrays.asList("text", "hint", "contentDescription");

        for (File layout : layouts) {
            Document doc = parseXml(layout);
            NodeList all = doc.getElementsByTagName("*");
            for (int i = 0; i < all.getLength(); i++) {
                Element el = (Element) all.item(i);
                for (String attrName : attributes) {
                    if (!el.hasAttributeNS(ANDROID_NS, attrName)) {
                        continue;
                    }
                    String value = attr(el, ANDROID_NS, attrName).trim();
                    if (!value.startsWith("@string/")) {
                        violations.add(describeElement(layout, el) + " tiene android:"
                                + attrName + "=\"" + value + "\" (debe usar @string/...)");
                    }
                }
            }
        }

        assertTrue("Textos literales en layouts:\n" + joinLines(violations), violations.isEmpty());
    }

    @Test
    public void screenRootsAvoidColorBackgroundOverdrawAndDeclareHeadings() throws Exception {
        List<File> layouts = listXmlFiles("src/main/res/layout");
        List<String> overdrawRoots = new ArrayList<>();
        int layoutsWithHeading = 0;

        for (File layout : layouts) {
            Document doc = parseXml(layout);
            Element root = doc.getDocumentElement();
            assertNotNull("Raíz XML nula en " + layout.getName(), root);
            if (COLOR_BACKGROUND_ATTR.equals(attr(root, ANDROID_NS, "background"))) {
                overdrawRoots.add(layout.getName());
            }

            NodeList all = doc.getElementsByTagName("*");
            for (int i = 0; i < all.getLength(); i++) {
                Element el = (Element) all.item(i);
                if ("true".equals(attr(el, ANDROID_NS, "accessibilityHeading"))) {
                    layoutsWithHeading++;
                    break;
                }
            }
        }

        assertTrue("Raíces con fondo colorBackground redundante: " + overdrawRoots,
                overdrawRoots.isEmpty());
        assertTrue("Se esperaban al menos " + MIN_HEADING_LAYOUTS
                        + " layouts con accessibilityHeading, encontrados: " + layoutsWithHeading,
                layoutsWithHeading >= MIN_HEADING_LAYOUTS);
    }

    @Test
    public void spanishPluralsIncludeOneManyAndOther() throws Exception {
        List<File> stringFiles = listXmlFiles("src/main/res/values-es");
        List<String> violations = new ArrayList<>();
        int pluralCount = 0;

        for (File file : stringFiles) {
            if (!file.getName().startsWith("strings")) {
                continue;
            }
            Document doc = parseXml(file);
            NodeList pluralsList = doc.getElementsByTagName("plurals");
            for (int i = 0; i < pluralsList.getLength(); i++) {
                pluralCount++;
                Element pluralEl = (Element) pluralsList.item(i);
                String name = pluralEl.getAttribute("name");
                NodeList items = pluralEl.getElementsByTagName("item");
                Set<String> quantities = new HashSet<>();
                for (int j = 0; j < items.getLength(); j++) {
                    Element item = (Element) items.item(j);
                    quantities.add(item.getAttribute("quantity"));
                }
                for (String required : Arrays.asList("one", "many", "other")) {
                    if (!quantities.contains(required)) {
                        violations.add(file.getName() + " -> <plurals name=\"" + name
                                + "\"> no tiene quantity=\"" + required + "\"");
                    }
                }
            }
        }

        assertTrue("Deben existir plurales en español", pluralCount > 0);
        assertTrue("Plurales incompletos en values-es:\n" + joinLines(violations),
                violations.isEmpty());
    }

    private static List<File> listXmlFiles(String relativeFromApp) {
        File dir = new File(relativeFromApp);
        if (!dir.isDirectory()) {
            dir = new File("app/" + relativeFromApp);
        }
        assertTrue("No existe el directorio de recursos: " + relativeFromApp, dir.isDirectory());

        File[] raw = dir.listFiles((d, name) -> name.endsWith(".xml"));
        assertNotNull("No se pudo listar " + dir.getPath(), raw);
        List<File> files = Arrays.asList(raw);
        Collections.sort(files);
        assertFalse("No hay archivos XML en " + dir.getPath(), files.isEmpty());
        return files;
    }

    private static Document parseXml(File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(file);
    }

    private static String attr(Element el, String namespace, String localName) {
        String value = el.getAttributeNS(namespace, localName);
        return value == null ? "" : value;
    }

    private static boolean ignoresLint(Element el, String issue) {
        String raw = attr(el, TOOLS_NS, "ignore");
        if (raw.trim().isEmpty()) {
            return false;
        }
        String[] parts = raw.split(",");
        for (String part : parts) {
            if (issue.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    private static String simpleTagName(Element el) {
        String tag = el.getTagName();
        int dot = tag.lastIndexOf('.');
        return dot >= 0 ? tag.substring(dot + 1) : tag;
    }

    private static String extractIdName(String rawId) {
        int slash = rawId.indexOf('/');
        return slash >= 0 ? rawId.substring(slash + 1) : rawId;
    }

    private static String describeElement(File layout, Element el) {
        String id = attr(el, ANDROID_NS, "id");
        String idSuffix = id.isEmpty() ? "" : " (" + id + ")";
        return layout.getName() + " -> <" + el.getTagName() + ">" + idSuffix;
    }

    private static String joinLines(List<String> lines) {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append("  - ").append(line).append('\n');
        }
        return sb.toString();
    }
}
