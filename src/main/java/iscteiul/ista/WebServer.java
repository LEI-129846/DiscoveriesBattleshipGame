package iscteiul.ista;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import iscteiul.ista.battleship.Tasks;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class WebServer {

    private static final Logger LOGGER = LogManager.getLogger(WebServer.class);
    private static HttpServer activeServer;

    private WebServer() {
    }

    public static synchronized HttpServer start() {
        String portValue = System.getProperty("PORT", System.getenv().getOrDefault("PORT", "3000"));
        return start(Integer.parseInt(portValue));
    }

    public static synchronized HttpServer start(int port) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", WebServer::handleIndex);
            server.createContext("/play", WebServer::handlePlay);
            server.setExecutor(null);
            server.start();
            activeServer = server;
            LOGGER.info("Battleship Web Server ativo na porta {}", server.getAddress().getPort());
            return server;
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao iniciar servidor HTTP na porta " + port, e);
        }
    }

    public static synchronized void stop() {
        if (activeServer != null) {
            activeServer.stop(0);
            activeServer = null;
        }
    }

    private static void handleIndex(HttpExchange exchange) throws IOException {
        byte[] html = getHtmlPage().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, html.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(html);
        }
    }

    private static void handlePlay(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        String input = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String result = executeGame(input);
        byte[] response = result.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    private static synchronized String executeGame(String input) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        try (PrintStream captureOut = new PrintStream(outputBuffer, true, StandardCharsets.UTF_8)) {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(captureOut);
            Tasks.taskB();
        } catch (NoSuchElementException e) {
            return outputBuffer.toString(StandardCharsets.UTF_8)
                    + "\n[Aviso] Entrada incompleta: introduza todas as linhas esperadas pelo jogo e tente novamente.";
        } catch (RuntimeException e) {
            return outputBuffer.toString(StandardCharsets.UTF_8)
                    + "\n[Erro na execução] " + e.getMessage();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return outputBuffer.toString(StandardCharsets.UTF_8);
    }

    private static String getHtmlPage() {
        return """
                <!DOCTYPE html>
                <html lang="pt">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Discoveries Battleship Game</title>
                  <style>
                    body { font-family: system-ui, sans-serif; max-width: 820px; margin: 2rem auto; padding: 0 1rem; background: #0f172a; color: #e2e8f0; }
                    h1 { color: #38bdf8; }
                    textarea, pre { width: 100%; box-sizing: border-box; font-family: monospace; font-size: 14px; border-radius: 8px; padding: 12px; }
                    textarea { height: 180px; background: #1e293b; color: #f8fafc; border: 1px solid #334155; }
                    button { margin-top: 10px; padding: 10px 20px; background: #0284c7; color: #fff; border: none; border-radius: 6px; font-weight: 600; cursor: pointer; }
                    button:hover { background: #0369a1; }
                    pre { min-height: 160px; background: #020617; color: #4ade80; border: 1px solid #1e293b; white-space: pre-wrap; }
                  </style>
                </head>
                <body>
                  <h1>Discoveries Battleship Game</h1>
                  <p>Introduza os comandos/coordenadas do jogo (uma instrução por linha) e clique em <strong>Executar</strong>:</p>
                  <textarea id="input" placeholder="Ex.: coordenadas dos navios e disparos..."></textarea>
                  <br>
                  <button onclick="runGame()">Executar</button>
                  <h3>Resultado</h3>
                  <pre id="output">A aguardar execução...</pre>
                  <script>
                    async function runGame() {
                      const out = document.getElementById('output');
                      out.textContent = 'A processar...';
                      const res = await fetch('/play', {
                        method: 'POST',
                        body: document.getElementById('input').value
                      });
                      out.textContent = await res.text();
                    }
                  </script>
                </body>
                </html>
                """;
    }
}
