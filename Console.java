class ConsoleHolder {
    static javax.swing.JFrame frame = null;
    static javax.swing.JTextPane textPane = null; 
    static javax.swing.text.StyledDocument doc = null;

    static void initConsole() {
        if (textPane == null) {
            frame = new javax.swing.JFrame("Hunt Console");
            textPane = new javax.swing.JTextPane();
            textPane.setEditable(false);
            textPane.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
            doc = textPane.getStyledDocument();
            var scrollPane = new javax.swing.JScrollPane(textPane);
            frame.add(scrollPane);
            frame.setSize(600, 400);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
            frame.setAlwaysOnTop(true); // Keep window on top of others
            frame.setVisible(true);
        }
    }
    
    static void print(Object text) {
        print(text, java.awt.Color.WHITE);  // Default black
    }

    static void print(Object text, java.awt.Color color) {

        initConsole();

        if (textPane != null && doc != null) {

            try {
                var style = javax.swing.text.StyleContext.getDefaultStyleContext().addStyle(null, null);
                javax.swing.text.StyleConstants.setForeground(style, color);
                String textStr = (text != null ? text.toString() : "null");
                int len = doc.getLength(); 
                var ts = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                doc.insertString(len, "(" + ts + ") " + "[*] " + textStr + "\n", style);
                textPane.setCaretPosition(doc.getLength());
            } catch (javax.swing.text.BadLocationException e) {

                return;

            } catch (Exception e) {

                return;
            
            }
        }
    }
}

ConsoleHolder.print("Console init OK");