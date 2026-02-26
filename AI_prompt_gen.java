// This script tests various HTTP methods against a given request-response pair with added tests for content-types.

var req = requestResponse.request();
var res = requestResponse.response();

var prompt = String.format("""
##### START CONTEXT #####

### HTTP Request:
%s

### HTTP Response:
%s

##### END CONTEXT #####

""", req, res);

logging().logToOutput(prompt);