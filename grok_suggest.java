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

class ScopeInfo {
    Set<String> paramNames = new HashSet();
    Set<String> sitemapHosts = new HashSet();
    Set<String> relevantSitemapHosts = new HashSet();
    List<HttpRequestResponse> scope;
    String targetHost;
    Map paramValues = new HashMap();
    Set<String> responseTechnologies = new HashSet();
    Set<String> riskyParams = new HashSet();
    Set statusCodes = new HashSet();

    {
        
        if (!requestResponse.request().isInScope()) {
            
            Rconsole.print("Warning! item is not in scope, data will be limited.", "warn");
            
            }
        
        try {
            scope = api().siteMap().requestResponses();
            targetHost = requestResponse.request().httpService().host();

            // Collect hosts
            scope.stream()
                 .filter(item -> item.httpService() != null)
                 .map(item -> item.httpService().host())
                 .forEach(sitemapHosts::add);

            // Filter relevant hosts
            sitemapHosts.stream()
                        .filter(host -> host != null && host.contains(targetHost))
                        .forEach(relevantSitemapHosts::add);

            // Collect params, values, risky flags, tech, status
            for (HttpRequestResponse scopeItem : scope) {
                HttpRequest request = scopeItem.request();
                if (request.isInScope() && request.hasParameters() && scopeItem.httpService() != null && scopeItem.httpService().host().contains(targetHost)) {
                    request.parameters().stream()
                           .forEach(param -> {
                               paramNames.add(param.name());
                               Set values = (Set) paramValues.get(param.name());
                               if (values == null) {
                                   values = new HashSet();
                                   paramValues.put(param.name(), values);
                               }
                               values.add(param.value());

                               // Flag risky params for vulns
                               String name = param.name().toLowerCase();
                               if (name.contains("id") || name.contains("user") || name.contains("file") || name.contains("path") || name.contains("url") || name.contains("redirect") || name.contains("query") || name.contains("token") || name.contains("auth") || name.contains("debug")) {
                                   riskyParams.add(param.name());
                               }
                           });
                }
                if (scopeItem.response() != null) {
                    HttpResponse response = scopeItem.response();
                    statusCodes.add(Integer.valueOf(response.statusCode()));

                    // Inline tech detection
                    if (response.hasHeader("X-Powered-By")) {
                        responseTechnologies.add(response.headerValue("X-Powered-By"));
                    }
                    String body = response.bodyToString();
                    if (body != null) {
                        // CMS
                        if (body.contains("wp-content") || body.contains("wordpress")) {
                            responseTechnologies.add("WordPress");
                        }
                        if (body.contains("drupal.js") || body.contains("drupal")) {
                            responseTechnologies.add("Drupal");
                        }
                        if (body.contains("joomla") || body.contains("com_content")) {
                            responseTechnologies.add("Joomla");
                        }
                        if (body.contains("magento")) {
                            responseTechnologies.add("Magento");
                        }
                        // Frameworks
                        if (body.contains("laravel_session") || body.contains("X-CSRF-TOKEN")) {
                            responseTechnologies.add("Laravel");
                        }
                        if (body.contains("django") || body.contains("csrftoken")) {
                            responseTechnologies.add("Django");
                        }
                        if (body.contains("rails") || body.contains("_csrf_token")) {
                            responseTechnologies.add("Ruby on Rails");
                        }
                        if (body.contains("springframework") || body.contains("JSESSIONID")) {
                            responseTechnologies.add("Spring");
                        }
                        // Libraries
                        if (body.contains("jquery")) {
                            responseTechnologies.add("jQuery");
                        }
                        if (body.contains("angular")) {
                            responseTechnologies.add("Angular");
                        }
                        // Servers
                        if (response.hasHeader("Server")) {
                            String server = response.headerValue("Server").toLowerCase();
                            if (server.contains("apache")) {
                                responseTechnologies.add("Apache");
                            }
                            if (server.contains("nginx")) {
                                responseTechnologies.add("Nginx");
                            }
                            if (server.contains("iis")) {
                                responseTechnologies.add("IIS");
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            var console = new Rconsole();
            console.print("ScopeInfo Error: " + e.getMessage(), "error");
        }
    }

    // Manual JSON for LLM (no Gson)
    String toJson() {
        
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"targetHost\":\"").append(targetHost == null ? "" : targetHost).append("\",");
        sb.append("\"paramNames\":").append(paramNames).append(",");
        sb.append("\"paramValues\":").append(paramValues).append(",");
        sb.append("\"relevantSitemapHosts\":").append(relevantSitemapHosts).append(",");
        sb.append("\"possibleTechnologies\":").append(responseTechnologies).append(",");
        sb.append("\"riskyParams\":").append(riskyParams).append(",");
        sb.append("\"statusCodes\":").append(statusCodes);
        sb.append("}");
        return sb.toString();
    }
}

var si = new ScopeInfo(); 

String API_KEY = "foobar";  // Replace with your key
String API_URL = "https://api.x.ai/v1/chat/completions";
String MODEL = "grok-3-mini";

var reqStr = requestResponse.request().toString();
var resStr = requestResponse.response().toString();

String prompt = String.format("""
    Analyze this HTTP request and response to detect the tech stack (e.g., from Server/headers, body patterns like JSON schemas or framework artifacts).
    Suggest 8-10 relative paths to manually check for bugs, tailored to the app context. Use external sources such as web and X.
    Prioritize paths likely to yield vulnerabilities and are related to the detected tech stack if applicable.
    Respond ONLY with a bulleted list of paths, no explanations or extra text. Avoid generic paths like /admin or /login unless highly relevant. We're looking for realistic, exploitable paths.
    Output ONLY a bulleted list like:
    - /path1
    - /path2?param=valuetocheck
    - /path3
    Be precise, no fluff.
    
    ### REQ ###
    %s
    
    ### RES ###
    %s

    ### HOST DATA JSON ###
    %s
    """, reqStr, resStr, si.toJson());

String jsonBody = String.format("""
    {
        "model": "%s",
        "messages": [
            {
                "role": "system",
                "content": "You are a bug bounty hunter. Suggest realistic, exploitable paths based on req/res analysis."
            },
            {
                "role": "user",
                "content": "%s"
            }
        ],
        "max_tokens": 2500,
        "temperature": 0.5,
        "search_parameters": {
          "mode": "auto"
        }
    }
    """, MODEL, prompt.replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t"));

try {
    var apiReq = HttpRequest.httpRequestFromUrl(API_URL)
        .withMethod("POST")
        .withHeader("Content-Type", "application/json")
        .withHeader("Authorization", "Bearer " + API_KEY)
        .withBody(jsonBody);

    var apiRes = api.http().sendRequest(apiReq).response();
    String resBody = apiRes.bodyToString();

    if (apiRes.statusCode() != 200 || api().utilities().jsonUtils().isValidJson(resBody) == false) {
        Rconsole.print("Grok API Error: " + apiRes.statusCode() + " - " + resBody, "error");
        return;
    }
    
    // Convert response to Json Object
    JsonNode resBodyNode = JsonNode.jsonNode(resBody);
    JsonObjectNode resBodyObject = resBodyNode.asObject();
    String citations = "";
    
    var paths = resBodyObject.get("choices").asArray().get(0).asObject().get("message").asObject().getString("content");
    
    if (resBodyObject.has("citations")) {

        List<JsonNode> citObj = resBodyObject.get("citations").asArray().asList();
        int citSize = citObj.size();
        String[] tmpArray = new String[citSize];
    
        for (int i = 0; i < citSize; i++) {
            tmpArray[i] = citObj.get(i).asString();
        }

        citations = "\n========= CITATIONS =========\n" + String.join("\n", tmpArray);

    }
    
    Rconsole.print("\n=== GROK PATH SUGGESTIONS ===\n" + paths + citations + "\n========================", "success");
} catch (Exception e) {
    Rconsole.print("Script Error: " + e.getMessage(), "error");
}
