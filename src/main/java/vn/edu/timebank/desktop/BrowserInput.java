package vn.edu.timebank.desktop;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/** A single-use, loopback-only bridge to browser device permissions. */
public class BrowserInput<T> implements AutoCloseable {
    private final HttpServer server;
    private final String origin, path="/"+UUID.randomUUID()+"/";
    private final CompletableFuture<T> result=new CompletableFuture<>();
    private final Map<String,String> resources;
    private final Function<String,T> parse;

    protected BrowserInput(Map<String,String> resources,Function<String,T> parse) throws IOException {
        this.resources=Map.copyOf(resources);
        this.parse=parse;
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),4);
        origin="http://127.0.0.1:"+server.getAddress().getPort();
        server.createContext(path,this::serve);
        server.start();
        result.orTimeout(65,TimeUnit.SECONDS).whenCompleteAsync((value,error)->server.stop(0));
    }

    public static BrowserInput<String> qr(String prefix) throws IOException {
        return new BrowserInput<>(Map.of("","/desktop/scan.html","scan.js","/desktop/scan.js",
                "jsQR.js","/static/assets/jsQR.js"), raw -> {
            if(!raw.startsWith(prefix))throw new IllegalArgumentException();
            String code=raw.substring(prefix.length());
            if(!code.matches("[0-9]{6}"))throw new IllegalArgumentException();
            return code;
        });
    }

    public URI uri(){return URI.create(origin+path);}
    public CompletableFuture<T> result(){return result;}
    public void browse() throws IOException {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE))
            throw new IOException("Không mở được trình duyệt. Bạn vẫn có thể nhập thủ công.");
        Desktop.getDesktop().browse(uri());
    }
    @Override public void close(){result.cancel(false);}

    private void serve(HttpExchange request) throws IOException {
        try(request) {
            var headers=request.getResponseHeaders();
            headers.set("Cache-Control","no-store");
            headers.set("Referrer-Policy","no-referrer");
            headers.set("Content-Security-Policy","default-src 'none'; script-src 'self'; style-src 'unsafe-inline'; media-src blob:; img-src blob:; connect-src 'self'; frame-ancestors 'none'");
            headers.set("X-Content-Type-Options","nosniff");
            String route=request.getRequestURI().getRawPath();
            if(!origin.equals("http://"+request.getRequestHeaders().getFirst("Host")) || !route.startsWith(path)){
                request.sendResponseHeaders(403,-1);return;
            }
            var name=route.substring(path.length());
            if(request.getRequestMethod().equals("GET") && resources.containsKey(name)) {
                headers.set("Content-Type",(name.isEmpty()?"text/html":"text/javascript")+"; charset=utf-8");
                try(var stream=BrowserInput.class.getResourceAsStream(resources.get(name))) {
                    if(stream==null){request.sendResponseHeaders(404,-1);return;}
                    byte[] bytes=stream.readAllBytes();
                    request.sendResponseHeaders(200,bytes.length);
                    request.getResponseBody().write(bytes);
                }
                return;
            }
            if(!name.equals("fix") || !request.getRequestMethod().equals("POST") ||
                !origin.equals(request.getRequestHeaders().getFirst("Origin")) ||
                !"1".equals(request.getRequestHeaders().getFirst("X-TimeBank-Fix"))) {
                request.sendResponseHeaders(403,-1);return;
            }
            byte[] bytes=request.getRequestBody().readNBytes(129);
            if(bytes.length>128){request.sendResponseHeaders(413,-1);return;}
            String raw=new String(bytes,StandardCharsets.UTF_8);
            if(raw.equals("cancel")){
                request.sendResponseHeaders(204,-1);
                result.completeExceptionally(new IOException("Đã hủy. Bạn vẫn có thể nhập thủ công."));
                return;
            }
            try {
                T value=parse.apply(raw);
                request.sendResponseHeaders(204,-1);
                result.complete(value);
            } catch (IllegalArgumentException e) {request.sendResponseHeaders(400,-1);}
        }
    }
}
