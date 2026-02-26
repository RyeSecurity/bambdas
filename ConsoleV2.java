class Rconsole {
    javax.swing.JFrame frame = null;
    javax.swing.JTextPane textPane = null;
    javax.swing.text.StyledDocument doc = null;
    javax.swing.JScrollPane scrollPane = null;

    void initConsole() {
        if (frame == null) {
            frame = new javax.swing.JFrame("Hunt Console");
            textPane = new javax.swing.JTextPane();
            textPane.setEditable(false);
            textPane.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
            doc = textPane.getStyledDocument();
            scrollPane = new javax.swing.JScrollPane(textPane);
            frame.add(scrollPane);
            frame.setSize(600, 400);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
            frame.setAlwaysOnTop(true);
            frame.setVisible(true);
        }
    }

    void print(Object text) {
        print(text, "default");
    }

    void print(Object text, String severity) {
        java.awt.Color color;
        switch (severity) {
            case "info": color = java.awt.Color.CYAN; break;
            case "success": color = java.awt.Color.GREEN; break;
            case "warn": color = java.awt.Color.ORANGE; break;
            case "error": color = java.awt.Color.RED; break;
            case "none": color = null; break;
            default: color = java.awt.Color.WHITE;
        }

        initConsole();

        if (textPane != null && doc != null) {
            try {
                var styleContext = javax.swing.text.StyleContext.getDefaultStyleContext();
                var ts = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                String marker = "[*] ";
                String textStr = (text != null ? text.toString() : "null");

                var textStyle = styleContext.addStyle(null, null);
                javax.swing.text.StyleConstants.setForeground(textStyle, java.awt.Color.WHITE);

                if (color != null) {
                    doc.insertString(doc.getLength(), "(" + ts + ") ", textStyle);
                    var markerStyle = styleContext.addStyle(null, null);
                    javax.swing.text.StyleConstants.setForeground(markerStyle, color);
                    doc.insertString(doc.getLength(), marker, markerStyle);
                }

                doc.insertString(doc.getLength(), textStr + "\n", textStyle);
                textPane.setCaretPosition(doc.getLength());
            } catch (Exception e) {
                logging().logToOutput("Rconsole Error: " + e.toString());
            }
        } else {
            logging().logToOutput(text);
        }
    }

    void printButton(String label, Runnable onClick) {
        initConsole();
        if (textPane != null && doc != null) {
            try {
                javax.swing.JButton button = new javax.swing.JButton(label);
                button.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
                button.addActionListener(e -> onClick.run());

                int pos = doc.getLength();
                doc.insertString(pos, "\n", null); // start on new line
                textPane.setCaretPosition(pos);
                textPane.insertComponent(button);
                textPane.setCaretPosition(doc.getLength());
            } catch (Exception e) {
                logging().logToOutput("Rconsole Button Error: " + e.toString());
            }
        }
    }
}

// Example usage
var Rconsole = new Rconsole();
Rconsole.print("Console init OK", "info");
// Exaple button usage.
// Rconsole.printButton("Click Me!", () -> Rconsole.print("Button pressed!", "success"));

