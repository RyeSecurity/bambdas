class SimpleStats {
    static double mean(int[] values) {
        double sum = 0;
        for (int v : values) sum += v;
        return sum / values.length;
    }
    
    static double mean(long[] values) {
        double sum = 0;
        for (long v : values) sum += v;
        return sum / values.length;
    }
    
    static double stdDev(int[] values) {
        double m = mean(values);
        double sumSq = 0;
        for (int v : values) sumSq += Math.pow(v - m, 2);
        return Math.sqrt(sumSq / values.length);
    }
    
    static double stdDev(long[] values) {
        double m = mean(values);
        double sumSq = 0;
        for (long v : values) sumSq += Math.pow(v - m, 2);
        return Math.sqrt(sumSq / values.length);
    }
    
    static int mode(int[] values) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (int v : values) counts.put(v, counts.getOrDefault(v, 0) + 1);
        return Collections.max(counts.entrySet(), Map.Entry.comparingByValue()).getKey();
    }
}

class Rconsole {
    javax.swing.JTextPane textPane = null;
    javax.swing.text.StyledDocument doc = null;
    java.awt.Frame[] frames = java.awt.Frame.getFrames();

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
            case "info":
                color = java.awt.Color.CYAN;
                break;
            case "success":
                color = java.awt.Color.GREEN;
                break;
            case "warn":
                color = java.awt.Color.ORANGE;
                break;
            case "error":
                color = java.awt.Color.RED;
                break;
            case "none":
                color = null;
                break;
            default:
                color = java.awt.Color.WHITE;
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
            } catch (javax.swing.text.BadLocationException e) {
                logging().logToOutput("how" + e.toString());
            } catch (Exception e) {
                logging().logToOutput("stupid" + e.toString());
            }
        } else {
            logging().logToOutput(text);
        }
    }
}

var Rconsole = new Rconsole();

String[] methods = {
    "GET",
    "POST",
    "PUT",
    "DELETE",
    "PATCH",
    "HEAD",
    "OPTIONS",
    "TRACE",
    "CONNECT"
};

var initialReq = requestResponse.request();
var baseStatus = requestResponse.statusCode(); // Keep as short
var baseLength = requestResponse.response().toString().length();

List<String> testNames = new ArrayList<>();
List<Integer> lengths = new ArrayList<>();
List<Short> statuses = new ArrayList<>(); // Changed to Short for statusCode()
List<Long> times = new ArrayList<>();

Rconsole.print("Starting method tests...", "default");

long startTime;
for (int i = 0; i < methods.length; i++) {
    String method = methods[i];
    var req = initialReq.withMethod(method);

    if (method.equals("POST") || method.equals("PATCH") || method.equals("PUT") || method.equals("DELETE")) {
        // Base Request Test
        startTime = System.currentTimeMillis();
        var baseReq = req.hasHeader("Content-Length")
            ? req.withUpdatedHeader("Content-Length", "0")
            : req.withAddedHeader("Content-Length", req.body() != null ? Integer.toString(req.body().length()) : "0");
        var baseRes = api().http().sendRequest(baseReq).response();
        long baseTime = System.currentTimeMillis() - startTime;
        testNames.add(method + " Base");
        lengths.add(baseRes.toString().length());
        statuses.add(baseRes.statusCode()); // Now Short
        times.add(baseTime);

        // Without Content-Length Test (skip for POST/PATCH/PUT)
        if (!method.equals("POST") && !method.equals("PATCH") && !method.equals("PUT")) {
            startTime = System.currentTimeMillis();
            var noContentLengthReq = req.withRemovedHeader("Content-Length");
            var noContentLengthRes = api().http().sendRequest(noContentLengthReq).response();
            long noContentTime = System.currentTimeMillis() - startTime;
            testNames.add(method + " (Without Content-Length)");
            lengths.add(noContentLengthRes.toString().length());
            statuses.add(noContentLengthRes.statusCode()); // Now Short
            times.add(noContentTime);
        }

        // JSON Empty Test
        startTime = System.currentTimeMillis();
        String jsonBody = "{}";
        var jsonReq = req.withBody(jsonBody);
        jsonReq = jsonReq.hasHeader("Content-Type")
            ? jsonReq.withUpdatedHeader("Content-Type", "application/json")
            : jsonReq.withAddedHeader("Content-Type", "application/json");
        jsonReq = jsonReq.hasHeader("Content-Length")
            ? jsonReq.withUpdatedHeader("Content-Length", Integer.toString(jsonBody.length()))
            : jsonReq.withAddedHeader("Content-Length", Integer.toString(jsonBody.length()));
        var jsonRes = api().http().sendRequest(jsonReq).response();
        long jsonTime = System.currentTimeMillis() - startTime;
        testNames.add(method + " (JSON Empty)");
        lengths.add(jsonRes.toString().length());
        statuses.add(jsonRes.statusCode()); // Now Short
        times.add(jsonTime);

        // XML Empty Test
        startTime = System.currentTimeMillis();
        String xmlBody = "<?xml version=\"1.0\"?><root></root>";
        var xmlReq = req.withBody(xmlBody);
        xmlReq = xmlReq.hasHeader("Content-Type")
            ? xmlReq.withUpdatedHeader("Content-Type", "application/xml")
            : xmlReq.withAddedHeader("Content-Type", "application/xml");
        xmlReq = xmlReq.hasHeader("Content-Length")
            ? xmlReq.withUpdatedHeader("Content-Length", Integer.toString(xmlBody.length()))
            : xmlReq.withAddedHeader("Content-Length", Integer.toString(xmlBody.length()));
        var xmlRes = api().http().sendRequest(xmlReq).response();
        long xmlTime = System.currentTimeMillis() - startTime;
        testNames.add(method + " (XML Empty)");
        lengths.add(xmlRes.toString().length());
        statuses.add(xmlRes.statusCode()); // Now Short
        times.add(xmlTime);

        // Form-Encoded Empty Test
        startTime = System.currentTimeMillis();
        String formBody = "";
        var formReq = req.withBody(formBody);
        formReq = formReq.hasHeader("Content-Type")
            ? formReq.withUpdatedHeader("Content-Type", "application/x-www-form-urlencoded")
            : formReq.withAddedHeader("Content-Type", "application/x-www-form-urlencoded");
        formReq = formReq.hasHeader("Content-Length")
            ? formReq.withUpdatedHeader("Content-Length", "0")
            : formReq.withAddedHeader("Content-Length", "0");
        var formRes = api().http().sendRequest(formReq).response();
        long formTime = System.currentTimeMillis() - startTime;
        testNames.add(method + " (Form Empty)");
        lengths.add(formRes.toString().length());
        statuses.add(formRes.statusCode()); // Now Short
        times.add(formTime);

        // Multipart File Upload Dummy Test
        startTime = System.currentTimeMillis();
        String boundary = "----WebKitFormBoundary7MA4YWxkTrZu0gW";
        String fileBody =
            "--" + boundary + "\r\n" +
            "Content-Disposition: form-data; name=\"file\"; filename=\"empty.txt\"\r\n" +
            "Content-Type: application/octet-stream\r\n\r\n" +
            "\r\n" +
            "--" + boundary + "--";
        var fileReq = baseReq.withBody(fileBody);
        fileReq = fileReq.hasHeader("Content-Type")
            ? fileReq.withUpdatedHeader("Content-Type", "multipart/form-data; boundary=" + boundary)
            : fileReq.withAddedHeader("Content-Type", "multipart/form-data; boundary=" + boundary);
        fileReq = fileReq.hasHeader("Content-Length")
            ? fileReq.withUpdatedHeader("Content-Length", Integer.toString(fileBody.length()))
            : fileReq.withAddedHeader("Content-Length", Integer.toString(fileBody.length()));
        var fileRes = api().http().sendRequest(fileReq).response();
        long fileTime = System.currentTimeMillis() - startTime;
        testNames.add(method + " (File Upload Empty)");
        lengths.add(fileRes.toString().length());
        statuses.add(fileRes.statusCode()); // Now Short
        times.add(fileTime);

    } else {
        startTime = System.currentTimeMillis();
        var res = api().http().sendRequest(req).response();
        long time = System.currentTimeMillis() - startTime;
        testNames.add(method);
        lengths.add(res.toString().length());
        statuses.add(res.statusCode()); // Now Short
        times.add(time);
    }
}

// Convert lists to arrays for SimpleStats
int[] lengthArray = lengths.stream().mapToInt(Integer::intValue).toArray();
int[] statusArray = statuses.stream().mapToInt(Short::intValue).toArray(); // Cast Short to int
long[] timeArray = times.stream().mapToLong(Long::longValue).toArray();

// Compute outliers
double lenMean = SimpleStats.mean(lengthArray);
double lenStd = SimpleStats.stdDev(lengthArray);
int statusMode = SimpleStats.mode(statusArray);
double timeMean = SimpleStats.mean(timeArray);
double timeStd = SimpleStats.stdDev(timeArray);

Rconsole.print("Length mean: " + Math.round(lenMean) + " ± " + Math.round(lenStd) + " | Status mode: " + statusMode, "info");

for (int i = 0; i < testNames.size(); i++) {
    String test = testNames.get(i);
    int len = lengths.get(i);
    short stat = statuses.get(i); // Use short here
    long t = times.get(i);
    
    boolean lenOutlier = Math.abs(len - lenMean) > 2 * lenStd;
    boolean statOutlier = stat != statusMode; // Compare shorts directly (promotes to int)
    boolean timeOutlier = Math.abs(t - timeMean) > 2 * timeStd;
    
    int outlierCount = (lenOutlier ? 1 : 0) + (statOutlier ? 1 : 0) + (timeOutlier ? 1 : 0);
    
    String sev;
    switch (outlierCount) {
        case 0:
            sev = "default";
            break;
        case 1:
            sev = "warn";
            break;
        case 2:
            sev = "error";
            break;
        case 3:
            sev = "error";
            break;
        default:
            sev = "none";
    }
    
    String marker = outlierCount > 0 ? "[OUTLIER] " : "[normal] ";
    String details = test + "\n" +
        "Len: " + len + (lenOutlier ? " (diff: " + Math.round((len - lenMean)/lenStd) + "σ)" : "") + "\n" +
        "Status: " + stat + (statOutlier ? " (vs mode " + statusMode + ")" : "") + "\n" +
        "Time: " + t + "ms" + (timeOutlier ? " (diff: " + Math.round((t - timeMean)/timeStd) + "σ)" : "");
    
    Rconsole.print(marker + details, sev);
}