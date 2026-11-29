package com.syaepuddin.framejs.engine;

/**
 * Menyediakan HTML wrapper dan injeksi jam virtual deterministik untuk WebView.
 */
public class DeterministicClockInjector {

    public static String wrapHtml(String userJs, int width, int height, String bgColor, int fps) {
        return wrapHtml(userJs, width, height, bgColor, fps, false);
    }

    public static String wrapHtml(String userJs, int width, int height, String bgColor, int fps, boolean isPreview) {
        if (bgColor == null || bgColor.trim().isEmpty()) {
            bgColor = "#0F172A";
        }

        if (isPreview) {
            return "<!DOCTYPE html>\n" +
                    "<html>\n" +
                    "<head>\n" +
                    "<meta charset=\"utf-8\">\n" +
                    "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, user-scalable=no\">\n" +
                    "<style>\n" +
                    "  * { box-sizing: border-box; }\n" +
                    "  html, body {\n" +
                    "    margin: 0; padding: 0;\n" +
                    "    width: 100%;\n" +
                    "    height: 100%;\n" +
                    "    background-color: " + bgColor + ";\n" +
                    "    overflow: hidden;\n" +
                    "    display: flex;\n" +
                    "    justify-content: center;\n" +
                    "    align-items: center;\n" +
                    "  }\n" +
                    "  canvas {\n" +
                    "    display: block;\n" +
                    "    max-width: 100%;\n" +
                    "    max-height: 100%;\n" +
                    "    aspect-ratio: " + width + " / " + height + ";\n" +
                    "    object-fit: contain;\n" +
                    "    background-color: " + bgColor + ";\n" +
                    "  }\n" +
                    "</style>\n" +
                    "</head>\n" +
                    "<body>\n" +
                    "<canvas id=\"canvas\" width=\"" + width + "\" height=\"" + height + "\"></canvas>\n" +
                    "<script>\n" +
                    "(function() {\n" +
                    "  var cvs = document.getElementById('canvas');\n" +
                    "  if (cvs) {\n" +
                    "    var ctx = cvs.getContext('2d');\n" +
                    "    if (ctx) {\n" +
                    "      ctx.fillStyle = '" + bgColor + "';\n" +
                    "      ctx.fillRect(0, 0, " + width + ", " + height + ");\n" +
                    "    }\n" +
                    "  }\n" +
                    "})();\n" +
                    "</script>\n" +
                    "<script>\n" +
                    "try {\n" +
                    userJs + "\n" +
                    "} catch(err) {\n" +
                    "  console.error('FrameJS Preview Error:', err);\n" +
                    "}\n" +
                    "</script>\n" +
                    "</body>\n" +
                    "</html>";
        }

        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "<head>\n" +
                "<meta charset=\"utf-8\">\n" +
                "<meta name=\"viewport\" content=\"width=" + width + ", height=" + height + ", initial-scale=1.0\">\n" +
                "<style>\n" +
                "  * { box-sizing: border-box; }\n" +
                "  html, body {\n" +
                "    margin: 0; padding: 0;\n" +
                "    width: " + width + "px;\n" +
                "    height: " + height + "px;\n" +
                "    background-color: " + bgColor + ";\n" +
                "    overflow: hidden;\n" +
                "    display: flex;\n" +
                "    justify-content: center;\n" +
                "    align-items: center;\n" +
                "  }\n" +
                "  canvas {\n" +
                "    display: block;\n" +
                "    width: " + width + "px !important;\n" +
                "    height: " + height + "px !important;\n" +
                "    background-color: " + bgColor + ";\n" +
                "  }\n" +
                "</style>\n" +
                "<script>\n" +
                "(function() {\n" +
                "  var currentTime = 0;\n" +
                "  var startTime = Date.now();\n" +
                "  var frameDelta = 1000 / " + fps + ";\n" +
                "  var rafCallbacks = [];\n" +
                "  var nextRafId = 1;\n" +
                "\n" +
                "  window.__initClock = function(fpsVal) {\n" +
                "    currentTime = 0;\n" +
                "    frameDelta = 1000 / (fpsVal || " + fps + ");\n" +
                "    rafCallbacks = [];\n" +
                "  };\n" +
                "\n" +
                "  window.performance.now = function() {\n" +
                "    return currentTime;\n" +
                "  };\n" +
                "\n" +
                "  var originalDateNow = Date.now;\n" +
                "  Date.now = function() {\n" +
                "    return startTime + currentTime;\n" +
                "  };\n" +
                "\n" +
                "  window.requestAnimationFrame = function(cb) {\n" +
                "    var id = nextRafId++;\n" +
                "    rafCallbacks.push({ id: id, cb: cb });\n" +
                "    return id;\n" +
                "  };\n" +
                "\n" +
                "  window.cancelAnimationFrame = function(id) {\n" +
                "    rafCallbacks = rafCallbacks.filter(function(item) { return item.id !== id; });\n" +
                "  };\n" +
                "\n" +
                "  window.__stepFrame = function() {\n" +
                "    var currentCallbacks = rafCallbacks.slice();\n" +
                "    rafCallbacks = [];\n" +
                "    for (var i = 0; i < currentCallbacks.length; i++) {\n" +
                "      try {\n" +
                "        currentCallbacks[i].cb(currentTime);\n" +
                "      } catch (e) {\n" +
                "        console.error('FrameJS RAF Error:', e);\n" +
                "      }\n" +
                "    }\n" +
                "    currentTime += frameDelta;\n" +
                "    var cvs = document.getElementById('canvas') || document.querySelector('canvas');\n" +
                "    if (cvs) {\n" +
                "      try {\n" +
                "        return cvs.toDataURL('image/jpeg', 0.95);\n" +
                "      } catch (e) {\n" +
                "        console.error('toDataURL Error:', e);\n" +
                "      }\n" +
                "    }\n" +
                "    return null;\n" +
                "  };\n" +
                "})();\n" +
                "</script>\n" +
                "</head>\n" +
                "<body>\n" +
                "<canvas id=\"canvas\" width=\"" + width + "\" height=\"" + height + "\"></canvas>\n" +
                "<script>\n" +
                "(function() {\n" +
                "  var cvs = document.getElementById('canvas');\n" +
                "  if (cvs) {\n" +
                "    var ctx = cvs.getContext('2d');\n" +
                "    if (ctx) {\n" +
                "      ctx.fillStyle = '" + bgColor + "';\n" +
                "      ctx.fillRect(0, 0, " + width + ", " + height + ");\n" +
                "    }\n" +
                "  }\n" +
                "})();\n" +
                "</script>\n" +
                "<script>\n" +
                "try {\n" +
                userJs + "\n" +
                "} catch(err) {\n" +
                "  console.error('FrameJS User JS Error:', err);\n" +
                "}\n" +
                "</script>\n" +
                "</body>\n" +
                "</html>";
    }
}
