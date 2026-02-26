class Rconsole {

    javax.swing.JTextPane textPane = null;
    javax.swing.text.StyledDocument doc = null;
    java.awt.Frame[] frames = java.awt.Frame.getFrames();

    // Init
    {
        for (java.awt.Frame f : frames) {
            if (f instanceof javax.swing.JFrame && f.isShowing() && ((javax.swing.JFrame) f).getTitle().equals("Hunt Console")) {
                try {
                    var frame = (javax.swing.JFrame) f;
                    var contentPane = frame.getContentPane();
                    if (contentPane.getComponentCount() > 0) {
                        var scrollPane = (javax.swing.JScrollPane) contentPane.getComponent(0);
                        if (scrollPane.getViewport() != null && scrollPane.getViewport().getComponentCount() > 0) {
                            textPane = (javax.swing.JTextPane) scrollPane.getViewport().getComponent(0);
                            doc = textPane.getStyledDocument();
                        }
                    }
                } catch (Exception e) {
                    logging().logToOutput("freak: " + e.toString());
                }
                break;
            }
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

    // NEW: Print a button inline with console text
    void printButton(String label, Runnable onClick) {
        if (textPane != null && doc != null) {
            try {
                javax.swing.JButton button = new javax.swing.JButton(label);
                button.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
                button.addActionListener(e -> onClick.run());

                // Insert a newline before the button so it acts like a log entry
                doc.insertString(doc.getLength(), "\n", null);
                textPane.setCaretPosition(doc.getLength());
                textPane.insertComponent(button);
                doc.insertString(doc.getLength(), "\n", null); // move caret after button
                textPane.setCaretPosition(doc.getLength());
            } catch (Exception e) {
                logging().logToOutput("Rconsole Button Error: " + e.toString());
            }
        }
    }
}

var Rconsole = new Rconsole();
