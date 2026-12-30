package vn.edu.timebank.desktop;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import static org.junit.jupiter.api.Assertions.*;

/** Checks the GUI Builder files and their matching guarded Java sections without starting a server. */
class DesignerFormsTest {
    private final Path root=Path.of("src/main/java/vn/edu/timebank/desktop");

    @Test void everyFormOwnsItsComponentsAndEvents() throws Exception {
        var factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        var builder=factory.newDocumentBuilder();
        var event=Pattern.compile("//GEN-FIRST:event_(\\w+)");
        try(var files=Files.walk(root)){
            var forms=files.filter(f->f.toString().endsWith(".form")).toList();
            assertEquals(56,forms.size());
            for(var path:forms){
                String name=path.getFileName().toString().replace(".form","");
                String source=Files.readString(path.resolveSibling(name+".java"));
                int begin=source.indexOf("//GEN-BEGIN:initComponents"),end=source.indexOf("//GEN-END:initComponents");
                assertTrue(begin>=0 && end>begin,name);
                String generated=source.substring(begin,end);
                String outside=source.substring(0,begin)+source.substring(end);
                assertFalse(outside.contains("setContentPane(")||outside.contains("removeAll()")||outside.contains("setLayout("),name);
                var xml=builder.parse(path.toFile());
                String type = xml.getDocumentElement().getAttribute("type").replaceFirst(".*\\.", "").replace("FormInfo", "");
                assertTrue(source.contains("extends javax.swing." + type) || source.contains("extends " + type), name);
                var nodes=xml.getElementsByTagName("*");
                var actions=new HashSet<String>();
                var components=new HashSet<String>();
                for(int i=0;i<nodes.getLength();i++){
                    var element=(Element)nodes.item(i);
                    if (element.getAttribute("name").equals("text")) {
                        assertFalse(java.util.Set.of("...", "…").contains(element.getAttribute("value").strip()), name);
                    }
                    if(element.hasAttribute("class") && element.hasAttribute("name")){
                        String id=element.getAttribute("name");
                        assertTrue(components.add(id),name+" duplicate "+id);
                        assertTrue(generated.contains(id+" = new "),name+" "+id);
                    }
                    if(element.getTagName().equals("EventHandler")){
                        String handler=element.getAttribute("handler");
                        actions.add(handler);
                        assertTrue(generated.contains(handler+"("),name+" "+handler);
                    }
                    if(element.getTagName().equals("Image") && element.getAttribute("iconType").equals("3")){
                        String resource=element.getAttribute("name");
                        assertNotNull(getClass().getResource(resource),name+" "+resource);
                    }
                }
                var handlers=new HashSet<String>();
                var match=event.matcher(source);
                while(match.find())handlers.add(match.group(1));
                assertEquals(actions,handlers,name);
            }
        }
    }
}
