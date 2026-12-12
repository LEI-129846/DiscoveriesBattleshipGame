package iscteiul.ista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class WebServerTest {

    @Test
    void testWebServerEndpoints() throws Exception {
        HttpServer server = WebServer.start(0);
        int port = server.getAddress().getPort();
        HttpClient client = HttpClient.newHttpClient();
        try {
            assertThrows(IllegalStateException.class, () -> WebServer.start(port));

            HttpResponse<String> indexRes = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, indexRes.statusCode());
            assertTrue(indexRes.body().contains("Discoveries Battleship Game"));

            HttpResponse<String> getPlayRes = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/play")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(405, getPlayRes.statusCode());

            HttpResponse<String> postPlayRes = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/play"))
                            .POST(HttpRequest.BodyPublishers.ofString(""))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, postPlayRes.statusCode());
            assertTrue(postPlayRes.body().contains("Entrada incompleta"));
        } finally {
            WebServer.stop();
            WebServer.stop();
        }
    }

    @Test
    void testAppEntryPoints() {
        System.setProperty("PORT", "0");
        try {
            App.main(new String[]{});
        } finally {
            WebServer.stop();
            System.clearProperty("PORT");
        }

        InputStream originalIn = System.in;
        try {
            System.setIn(new ByteArrayInputStream(new byte[0]));
            String[] cliArgs = new String[]{"--cli"};
            assertThrows(NoSuchElementException.class, () -> App.main(cliArgs));
        } finally {
            System.setIn(originalIn);
        }
    }
}
