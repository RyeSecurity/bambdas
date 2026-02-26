class SimpleStats {

    static final double Z_THRESHOLD = 2.0;
    /*
    Rule-of-thumb thresholds:

    1.0 — very sensitive (lots of false positives)
    1.5 — sensitive (good if you want to catch subtle diffs)
    2.0 — balanced, common for quick fuzzing alerts
    2.5–3.0 — strict (only big anomalies)
    */

    static double mean(int[] values) {
        if (values == null || values.length == 0) return Double.NaN;
        double sum = 0;
        for (int v : values) sum += v;
        return sum / values.length;
    }

    static double mean(long[] values) {
        if (values == null || values.length == 0) return Double.NaN;
        double sum = 0;
        for (long v : values) sum += v;
        return sum / values.length;
    }

    static double stdDev(int[] values) {
        if (values == null || values.length < 2) return Double.NaN;
        double m = mean(values);
        double sumSq = 0;
        for (int v : values) sumSq += Math.pow(v - m, 2);
        return Math.sqrt(sumSq / (values.length - 1));
    }

    static double stdDev(long[] values) {
        if (values == null || values.length < 2) return Double.NaN;
        double m = mean(values);
        double sumSq = 0;
        for (long v : values) sumSq += Math.pow(v - m, 2);
        return Math.sqrt(sumSq / (values.length - 1));
    }

    static int mode(int[] values) {
        if (values == null || values.length == 0) return -1;
        Map<Integer, Integer> counts = new HashMap<>();
        for (int v : values) counts.put(v, counts.getOrDefault(v, 0) + 1);
        int maxCount = Collections.max(counts.values());
        List<Integer> candidates = new ArrayList<>();
        for (var entry : counts.entrySet()) {
            if (entry.getValue() == maxCount) candidates.add(entry.getKey());
        }
        return candidates.size() == 1 ? candidates.get(0) : -1; // -1 if tie
    }

    static double zScore(double value, double mean, double std) {
        if (Double.isNaN(std) || std == 0.0) return 0.0;
        return (value - mean) / std;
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

Map<String, List<String>> testNamesByMethod = new HashMap<>();
Map<String, List<Integer>> lengthsByMethod = new HashMap<>();
Map<String, List<Short>> statusesByMethod = new HashMap<>();
Map<String, List<Long>> timesByMethod = new HashMap<>();

Rconsole.print("Starting method tests...", "default");

long startTime;
for (String method : methods) {
    List<String> methodTestNames = testNamesByMethod.computeIfAbsent(method, k -> new ArrayList<>());
    List<Integer> methodLengths = lengthsByMethod.computeIfAbsent(method, k -> new ArrayList<>());
    List<Short> methodStatuses = statusesByMethod.computeIfAbsent(method, k -> new ArrayList<>());
    List<Long> methodTimes = timesByMethod.computeIfAbsent(method, k -> new ArrayList<>());

    var req = initialReq.withMethod(method);

    if (method.equals("POST") || method.equals("PUT") || method.equals("PATCH") || method.equals("DELETE")) {
        // Base Request Test
        startTime = System.currentTimeMillis();
        var baseReq = req.hasHeader("Content-Length")
            ? req.withUpdatedHeader("Content-Length", "0")
            : req.withAddedHeader("Content-Length", req.body() != null ? Integer.toString(req.body().length()) : "0");
        var baseRes = api().http().sendRequest(baseReq).response();
        long baseTime = System.currentTimeMillis() - startTime;
        methodTestNames.add(method + " Base");
        methodLengths.add(baseRes.toString().length());
        methodStatuses.add(baseRes.statusCode());
        methodTimes.add(baseTime);

        // Without Content-Length Test (skip for POST/PATCH/PUT)
        if (!method.equals("POST") && !method.equals("PATCH") && !method.equals("PUT")) {
            startTime = System.currentTimeMillis();
            var noContentLengthReq = req.withRemovedHeader("Content-Length");
            var noContentLengthRes = api().http().sendRequest(noContentLengthReq).response();
            long noContentTime = System.currentTimeMillis() - startTime;
            methodTestNames.add(method + " (Without Content-Length)");
            methodLengths.add(noContentLengthRes.toString().length());
            methodStatuses.add(noContentLengthRes.statusCode());
            methodTimes.add(noContentTime);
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
        methodTestNames.add(method + " (JSON Empty)");
        methodLengths.add(jsonRes.toString().length());
        methodStatuses.add(jsonRes.statusCode());
        methodTimes.add(jsonTime);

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
        methodTestNames.add(method + " (XML Empty)");
        methodLengths.add(xmlRes.toString().length());
        methodStatuses.add(xmlRes.statusCode());
        methodTimes.add(xmlTime);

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
        methodTestNames.add(method + " (Form Empty)");
        methodLengths.add(formRes.toString().length());
        methodStatuses.add(formRes.statusCode());
        methodTimes.add(formTime);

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
        methodTestNames.add(method + " (File Upload Empty)");
        methodLengths.add(fileRes.toString().length());
        methodStatuses.add(fileRes.statusCode());
        methodTimes.add(fileTime);

    } else {
        startTime = System.currentTimeMillis();
        var res = api().http().sendRequest(req).response();
        long time = System.currentTimeMillis() - startTime;
        methodTestNames.add(method);
        methodLengths.add(res.toString().length());
        methodStatuses.add(res.statusCode());
        methodTimes.add(time);
    }
}

Rconsole.print("Analyzing method tests...", "default");

for (String method : methods) {
    List<String> testNames = testNamesByMethod.get(method);
    if (testNames == null || testNames.isEmpty()) continue;
    List<Integer> lengthsList = lengthsByMethod.get(method);
    List<Short> statusesList = statusesByMethod.get(method);
    List<Long> timesList = timesByMethod.get(method);

    int size = testNames.size();

    // Convert lists to arrays for SimpleStats
    int[] lengths = lengthsList.stream().mapToInt(Integer::intValue).toArray();
    long[] times = timesList.stream().mapToLong(Long::longValue).toArray();
    int[] statuses = statusesList.stream().mapToInt(Short::intValue).toArray();

    double lenMean = SimpleStats.mean(lengths);
    double lenStd = SimpleStats.stdDev(lengths);
    double timeMean = SimpleStats.mean(times);
    double timeStd = SimpleStats.stdDev(times);
    int statusMode = SimpleStats.mode(statuses);

    for (int j = 0; j < size; j++) {
        String test = testNames.get(j);
        int len = lengths[j];
        short stat = (short) statuses[j];
        long t = times[j];

        double zLen = SimpleStats.zScore(len, lenMean, lenStd);
        double zTime = SimpleStats.zScore(t, timeMean, timeStd);
        boolean lenOutlier = Math.abs(zLen) > SimpleStats.Z_THRESHOLD;
        boolean statOutlier = stat != statusMode;
        boolean timeOutlier = Math.abs(zTime) > SimpleStats.Z_THRESHOLD;

        int outlierCount = (lenOutlier ? 1 : 0) + (statOutlier ? 1 : 0) + (timeOutlier ? 1 : 0);
        String sev;
        switch (outlierCount) {
            case 0:  sev = "default"; break;
            case 1:  sev = "warn";    break;
            default: sev = "error";   break;
        }

        String marker = outlierCount > 0 ? "[OUTLIER] " : "[normal] ";
        String details = test + "\n" +
            "Len: " + len + (lenOutlier ? " (" + Math.round(zLen) + "σ)" : "") + "\n" +
            "Status: " + stat + (statOutlier ? " (vs mode " + statusMode + ")" : "") + "\n" +
            "Time: " + t + "ms" + (timeOutlier ? " (" + Math.round(zTime) + "σ)" : "");
        Rconsole.print(marker + details, sev);
    }
}
