import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import java.io.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Scanner;
import java.util.Date;


abstract class DocumentGenerator {
    protected String outputPath, title;
    public DocumentGenerator(String o, String t){ outputPath=o; title=t; }
    abstract void generate() throws Exception;
    protected void logGeneration(){ System.out.println("Generated: "+outputPath); }
}

class PDFGenerator extends DocumentGenerator {
    private List<ContentBlock> blocks = new ArrayList<>();
    public PDFGenerator(String o, String t){ super(o,t); }
    public void add(ContentBlock b){ blocks.add(b); }

    @Override
    void generate() throws Exception {
        Document d = new Document();
        PdfWriter writer = null;
        try {
            writer = PdfWriter.getInstance(d, new FileOutputStream(outputPath));
            d.open();
            Paragraph p = new Paragraph(title, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18));
            p.setAlignment(Element.ALIGN_CENTER);
            d.add(p); d.add(new Paragraph("\n"));
            for (ContentBlock b : blocks) b.addTo(d);
            logGeneration();
        } finally {
            if (d!=null && d.isOpen()) d.close();
            if (writer!=null) writer.close();
        }
    }
}

interface ContentBlock { void addTo(Document d) throws Exception; }

class TextBlock implements ContentBlock {
    String text; int size;
    public TextBlock(String t,int s){ text=t; size=s; }
    public void addTo(Document d) throws Exception {
        d.add(new Paragraph(text, FontFactory.getFont(FontFactory.HELVETICA, size)));
        d.add(new Paragraph("\n"));
    }
}

class TableBlock implements ContentBlock {
    String[][] data; int cols;
    public TableBlock(String[][] d,int c){ data=d; cols=c; }
    public void addTo(Document d) throws Exception {
        PdfPTable t = new PdfPTable(cols); t.setWidthPercentage(100);
        for (String[] row: data) for (String cell: row) t.addCell(new PdfPCell(new Phrase(cell==null?"":cell)));
        d.add(t); d.add(new Paragraph("\n"));
    }
}

class ListBlock implements ContentBlock {
    List<String> items; boolean ord;
    public ListBlock(List<String> i,boolean o){ items=i; ord=o; }
    public void addTo(Document d) throws Exception {
        com.itextpdf.text.List l = new com.itextpdf.text.List(ord);
        for (String it: items) l.add(new ListItem(it));
        d.add(l); d.add(new Paragraph("\n"));
    }
}

class ImageBlock implements ContentBlock {
    String path; float scale; int align;
    public ImageBlock(String p,float s,int a){ path=p; scale=s; align=a; }
    public void addTo(Document d) throws Exception {
        try {
            Image i = Image.getInstance(path);
            i.scalePercent(scale); i.setAlignment(align);
            d.add(i); d.add(new Paragraph("\n"));
        } catch(Exception e){
            System.out.println("Image error: "+e.getMessage());
            d.add(new Paragraph("(Image not found: "+path+")"));
        }
    }
}

public class PDFGeneratorDemo {
    static Scanner s = new Scanner(System.in);

    static List<String> readF(String p) throws IOException {
        List<String> l = new ArrayList<>();
        try (BufferedReader b = new BufferedReader(new FileReader(p))){
            String line; while ((line=b.readLine())!=null) l.add(line);
        }
        return l;
    }

    static void log(String m){
        try (BufferedWriter b = new BufferedWriter(new FileWriter("generation_log.txt", true))){
            b.write(new Date()+": "+m+System.lineSeparator());
        } catch (IOException e){ System.err.println("Log error: "+e.getMessage()); }
    }

    static void menu(){ System.out.println("\n=== Menu ===\n1.Text 2.Table 3.List 4.Image 5.Import 6.Generate 7.Exit\nChoice: "); }

    static void text(PDFGenerator g){
        System.out.print("Text: "); String t = s.nextLine();
        System.out.print("Size: "); int sz = Integer.parseInt(s.nextLine().trim());
        g.add(new TextBlock(t, sz)); System.out.println("✓ Added!");
    }

    static void table(PDFGenerator g){
        System.out.print("Rows: "); int r = Integer.parseInt(s.nextLine().trim());
        System.out.print("Cols: "); int c = Integer.parseInt(s.nextLine().trim());
        String[][] d = new String[r][c];
        for (int i=0;i<r;i++) for (int j=0;j<c;j++){
            System.out.print("R"+(i+1)+"C"+(j+1)+": "); d[i][j] = s.nextLine();
        }
        g.add(new TableBlock(d, c)); System.out.println("✓ Added!");
    }

    static void list(PDFGenerator g){
        System.out.print("Count: "); int n = Integer.parseInt(s.nextLine().trim());
        System.out.print("Ordered(y/n): "); boolean o = s.nextLine().trim().toLowerCase().startsWith("y");
        List<String> it = new ArrayList<>();
        for (int i=0;i<n;i++){ System.out.print((i+1)+". "); it.add(s.nextLine()); }
        g.add(new ListBlock(it, o)); System.out.println("✓ Added!");
    }

    static void img(PDFGenerator g){
        System.out.print("Path: "); String p = s.nextLine();
        System.out.print("Scale%: "); float sc = Float.parseFloat(s.nextLine().trim());
        System.out.print("Align(1L,2C,3R): "); int ch = Integer.parseInt(s.nextLine().trim());
        int align = Element.ALIGN_CENTER; if (ch==1) align = Element.ALIGN_LEFT; else if (ch==3) align = Element.ALIGN_RIGHT;
        g.add(new ImageBlock(p, sc, align)); System.out.println("✓ Added!");
    }

    static void imp(PDFGenerator g){
        System.out.print("Path: "); String p = s.nextLine();
        try {
            g.add(new TextBlock("From: "+p, 12));
            for (String l : readF(p)) g.add(new TextBlock(l, 10));
            System.out.println("✓ Imported!");
        } catch (IOException e){ System.out.println("✗ Error: "+e.getMessage()); }
    }

    public static void main(String[] args){
        try {
            System.out.println("=== PDF Generator ===\nFormats: JPG,PNG,GIF,BMP\n");
            System.out.print("PDF Title: "); String t = s.nextLine();
            System.out.print("FileName (without .pdf): "); String f = s.nextLine().trim();
            if (!f.toLowerCase().endsWith(".pdf")) f = f + ".pdf";
            PDFGenerator g = new PDFGenerator(f, t);
            boolean run = true;
            while (run) {
                menu();
                String choice = s.nextLine().trim();
                switch (choice) {
                    case "1": text(g); break;
                    case "2": table(g); break;
                    case "3": list(g); break;
                    case "4": img(g); break;
                    case "5": imp(g); break;
                    case "6":
                        g.generate(); log("Generated: "+f);
                        System.out.println("✓ Done: "+f+"\nContinue(y/n): ");
                        run = s.nextLine().trim().toLowerCase().startsWith("y");
                        break;
                    case "7": System.out.println("Bye!"); run=false; break;
                    default: System.out.println("Invalid!"); break;
                }
            }
            s.close();
        } catch (Exception e){ System.err.println("Error: "+e.getMessage()); e.printStackTrace(); }
    }
}
