class SimpleStats {
    
    static final double Z_THRESHOLD = 2.0;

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
        int maxCount = Collections.max(counts.values());
        List<Integer> candidates = new ArrayList<>();
        for (var entry : counts.entrySet()) {
            if (entry.getValue() == maxCount) candidates.add(entry.getKey());
        }
        return candidates.size() == 1 ? candidates.get(0) : -1;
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

// User-agent fuzzing
String[] userAgents = {
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/114.0.0.0 Safari/537.36",
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 Version/15.1 Safari/605.1.15",
    "Mozilla/5.0 (X11; Linux x86_64) Gecko/20100101 Firefox/113.0",
    "Mozilla/5.0 (iPhone; CPU iPhone OS 15_2 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148",
    "Mozilla/5.0 (Linux; Android 11; Pixel 5) AppleWebKit/537.36 Chrome/99.0.4844.88 Mobile Safari/537.36",
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) HeadlessChrome/88.0.4324.96 Safari/537.36",
    "curl/7.64.1",
    "Wget/1.20.3 (linux-gnu)",
    "python-requests/2.25.1",
    "",
    "Arachni/v1",
    "sqlmap/1.5.2.9#dev"
};

var originalReq = requestResponse.request();

// Storage
List<String> uaList = new ArrayList<>();
int[] lengths = new int[userAgents.length];
int[] statuses = new int[userAgents.length];
long[] times = new long[userAgents.length];

long startTime;
for (int i = 0; i < userAgents.length; i++) {
    startTime = System.currentTimeMillis();
    String ua = userAgents[i];

    var req = originalReq.hasHeader("User-Agent")
        ? originalReq.withUpdatedHeader("User-Agent", ua)
        : originalReq.withAddedHeader("User-Agent", ua);

    var res = api().http().sendRequest(req).response();
    long respTime = System.currentTimeMillis() - startTime;

    uaList.add(ua.isEmpty() ? "<empty>" : ua);
    lengths[i] = res.toString().length();
    statuses[i] = res.statusCode();
    times[i] = respTime;
}

// Compute stats
double lenMean = SimpleStats.mean(lengths);
double lenStd = SimpleStats.stdDev(lengths);
int statusMode = SimpleStats.mode(statuses);
double timeMean = SimpleStats.mean(times);
double timeStd = SimpleStats.stdDev(times);

Rconsole.print("Length mean: " + Math.round(lenMean) + " ± " + Math.round(lenStd) + " | Status mode: " + statusMode, "info");

for (int i = 0; i < uaList.size(); i++) {
    String ua = uaList.get(i);
    int len = lengths[i];
    int stat = statuses[i];
    long t = times[i];

    double zLen = SimpleStats.zScore(len, lenMean, lenStd);
    double zTime = SimpleStats.zScore(t, timeMean, timeStd);

    boolean lenOutlier = Math.abs(zLen) > SimpleStats.Z_THRESHOLD;
    boolean statOutlier = stat != statusMode;
    boolean timeOutlier = Math.abs(zTime) > SimpleStats.Z_THRESHOLD;

    int outlierCount = (lenOutlier ? 1 : 0) + (statOutlier ? 1 : 0) + (timeOutlier ? 1 : 0);

    String sev;
    switch (outlierCount) {
        case 0: sev = "default"; break;
        case 1: sev = "warn"; break;
        default: sev = "error"; break;
    }

    String marker = outlierCount > 0 ? "[OUTLIER] " : "[normal] ";
    String details = ua + "\n" +
        "Len: " + len + (lenOutlier ? " (" + Math.round(zLen) + "σ)" : "") + "\n" +
        "Status: " + stat + (statOutlier ? " (vs mode " + statusMode + ")" : "") + "\n" +
        "Time: " + t + "ms" + (timeOutlier ? " (" + Math.round(zTime) + "σ)" : "");

    Rconsole.print(marker + details, sev);
}
