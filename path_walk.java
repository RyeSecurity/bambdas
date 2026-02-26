class SimpleStats {

    static final double Z_THRESHOLD = 1.5;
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

var originalReq = requestResponse.request();
var originalPath = originalReq.path();
var baseStatus = requestResponse.statusCode();
var baseLength = requestResponse.response().toString().length();

originalReq.httpService().host();

List<String> payloadList = new ArrayList<String>();
String[] pathNames = originalPath.split("/");
String tmpPath = "/";

if (pathNames.length <= 0) {
    
    Rconsole.print("No paths to test >:( ", "error");
    return;
    
    }

for (String pathName : pathNames) {
    
    if (pathName.length() == 0) {
        continue;
        }
    
    payloadList.add(tmpPath + pathName);
    payloadList.add(tmpPath + pathName + "/");
    tmpPath = tmpPath + pathName + "/";
    
    }

// Remove the initial path from our list
payloadList.remove(originalPath);

// Storage for all results
List<String> metricList = new ArrayList<>();
int[] lengths = new int[payloadList.size()];
int[] statuses = new int[payloadList.size()];
long[] times = new long[payloadList.size()]; // New: response times

long startTime;
for (int i = 0; i < payloadList.size(); i++) {
    
    startTime = System.currentTimeMillis();
    String payload = payloadList.get(i);
    
    var req = originalReq.withPath(payload);
    var res = api().http().sendRequest(req).response();
    long respTime = System.currentTimeMillis() - startTime;
    
    metricList.add(payload.isEmpty() ? "<empty>" : payload);
    lengths[i] = res.toString().length();
    statuses[i] = res.statusCode();
    times[i] = respTime;
    
}

// maths and stuff
double lenMean = SimpleStats.mean(lengths);
double lenStd = SimpleStats.stdDev(lengths);
int statusMode = SimpleStats.mode(statuses);
double timeMean = SimpleStats.mean(times); 
double timeStd = SimpleStats.stdDev(times);

Rconsole.print("Length mean: " + Math.round(lenMean) + " ± " + Math.round(lenStd) + " | Status mode: " + statusMode, "info");

for (int i = 0; i < metricList.size(); i++) {
    String payload = metricList.get(i);
    int len = lengths[i];
    int stat = statuses[i];
    long t = times[i];

    double zLen  = SimpleStats.zScore(len, lenMean, lenStd);
    double zTime = SimpleStats.zScore(t, timeMean, timeStd);

    boolean lenOutlier  = Math.abs(zLen) > SimpleStats.Z_THRESHOLD;
    boolean statOutlier = stat != statusMode;
    boolean timeOutlier = Math.abs(zTime) > SimpleStats.Z_THRESHOLD;

    int outlierCount = (lenOutlier ? 1 : 0) + (statOutlier ? 1 : 0) + (timeOutlier ? 1 : 0);

    String sev;
    switch (outlierCount) {
        case 0:  sev = "default"; break;
        case 1:  sev = "warn";    break;
        default: sev = "error";   break; // 2 or more
    }

    String marker = outlierCount > 0 ? "[OUTLIER] " : "[normal] ";
    String details = payload + "\n" +
        "Len: " + len + (lenOutlier ? " (" + Math.round(zLen) + "σ)" : "") + "\n" +
        "Status: " + stat + (statOutlier ? " (vs mode " + statusMode + ")" : "") + "\n" +
        "Time: " + t + "ms" + (timeOutlier ? " (" + Math.round(zTime) + "σ)" : "");

    Rconsole.print(marker + details, sev);
    Rconsole.printButton("Send to repeater", () -> api().repeater().sendToRepeater(originalReq.withPath(payload), originalReq.httpService().host()));
}