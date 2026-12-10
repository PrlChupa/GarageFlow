package com.garageflow.server;

import com.garageflow.config.AppConfig;
import com.garageflow.config.AppContext;
import com.garageflow.exception.BusinessRuleException;
import com.garageflow.exception.EntityNotFoundException;
import com.garageflow.exception.GarageFlowException;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.Payment;
import com.garageflow.model.RepairOrder;
import com.garageflow.model.RepairTask;
import com.garageflow.model.enums.OrderStatus;
import com.garageflow.repository.RepairOrderRepository.StatusChange;
import com.garageflow.service.PaymentService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Embedded HTTP server that exposes the repair orders of the same database the desktop application uses.
 *
 * <ul>
 *   <li>{@code GET /} - public page where a customer enters the order number and the last digits of the phone;</li>
 *   <li>{@code GET /api/track?order=&phone=} - public JSON for that page;</li>
 *   <li>{@code GET /staff}, {@code /api/staff/...} - staff dashboard and API, protected by HTTP Basic authentication.</li>
 * </ul>
 * It uses only the JDK ({@code com.sun.net.httpserver}), so no extra libraries are needed.
 */
public final class WebServer {
    private static final Logger LOG = Logger.getLogger(WebServer.class.getName());
    private static final String STAFF_REALM = "GarageFlow staff";
    private static final int MAX_FAILURES = 10;
    private static final long FAILURE_WINDOW_MS = 10 * 60_000L;

    private final AppContext ctx;
    private final ServerConfig config;
    private final Map<String, Deque<Long>> failures = new ConcurrentHashMap<>();
    private HttpServer server;
    private ExecutorService executor;

    public WebServer(AppContext ctx, ServerConfig config) {
        this.ctx = ctx;
        this.config = config;
    }

    public synchronized void start() throws IOException {
        if (server != null) {
            return;
        }
        HttpServer created = HttpServer.create(new InetSocketAddress(config.host(), config.port()), 0);
        executor = Executors.newFixedThreadPool(8, runnable -> {
            Thread thread = new Thread(runnable, "garageflow-web");
            thread.setDaemon(true);
            return thread;
        });
        created.setExecutor(executor);
        created.createContext("/", this::route);
        created.start();
        server = created;
        LOG.info("Web server listening on " + config.host() + ":" + port());
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            executor.shutdownNow();
            server = null;
            LOG.info("Web server stopped");
        }
    }

    public synchronized boolean isRunning() {
        return server != null;
    }

    /** @return the port actually bound (useful when the configured port is 0) */
    public synchronized int port() {
        return server == null ? config.port() : server.getAddress().getPort();
    }

    // ---------------------------------------------------------------- routing

    private void route(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod();
            addSecurityHeaders(ex);
            if (path.equals("/health")) {
                json(ex, 200, Map.of("status", "ok"));
            } else if (path.equals("/") || path.equals("/index.html")) {
                page(ex, method, "index.html");
            } else if (path.equals("/staff") || path.equals("/staff/")) {
                if (authorized(ex)) {
                    page(ex, method, "staff.html");
                }
            } else if (path.equals("/api/track")) {
                track(ex, method);
            } else if (path.startsWith("/api/staff/")) {
                if (authorized(ex)) {
                    staff(ex, method, path.substring("/api/staff/".length()));
                }
            } else {
                json(ex, 404, error("Not found"));
            }
        } catch (EntityNotFoundException e) {
            json(ex, 404, error(e.getMessage()));
        } catch (ValidationException e) {
            json(ex, 400, error(e.getMessage()));
        } catch (BusinessRuleException e) {
            json(ex, 409, error(e.getMessage()));
        } catch (GarageFlowException e) {
            LOG.log(Level.WARNING, "Request failed: " + ex.getRequestURI(), e);
            json(ex, 500, error(e.getMessage()));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Unexpected error: " + ex.getRequestURI(), e);
            json(ex, 500, error("Internal server error"));
        } finally {
            ex.close();
        }
    }

    // ---------------------------------------------------------------- public tracking

    private void track(HttpExchange ex, String method) throws IOException {
        if (!method.equals("GET")) {
            json(ex, 405, error("Method not allowed"));
            return;
        }
        Map<String, String> query = parseForm(ex.getRequestURI().getRawQuery());
        String ip = ex.getRemoteAddress().getAddress().getHostAddress();
        if (tooManyFailures(ip)) {
            ex.getResponseHeaders().set("Retry-After", "600");
            json(ex, 429, error("Too many attempts. Please try again in a few minutes."));
            return;
        }
        String number = query.getOrDefault("order", "").trim();
        String phone = digits(query.getOrDefault("phone", ""));
        RepairOrder order = null;
        if (!number.isEmpty() && phone.length() >= 4) {
            order = ctx.orders().findByNumber(number).orElse(null);
            if (order != null && !digits(ctx.customers().get(order.getCustomerId()).getPhone()).endsWith(phone)) {
                order = null;
            }
        }
        if (order == null) {
            recordFailure(ip);
            // Same answer for "no such order" and "wrong phone", so order numbers cannot be probed.
            json(ex, 404, error("Order not found. Check the order number and the last digits of your phone."));
            return;
        }
        json(ex, 200, publicView(order));
    }

    private Map<String, Object> publicView(RepairOrder order) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("orderNumber", order.getOrderNumber());
        view.put("status", order.getStatus());
        view.put("stages", List.of(OrderStatus.NEW, OrderStatus.DIAGNOSIS, OrderStatus.IN_PROGRESS, OrderStatus.COMPLETED));
        view.put("vehicle", order.getVehicleLabel());
        view.put("problem", order.getProblem());
        view.put("mechanic", order.getMechanicName());
        view.put("createdAt", order.getCreatedAt());
        view.put("plannedDate", order.getPlannedDate());
        view.put("completedAt", order.getCompletedAt());
        view.put("history", history(order));
        view.put("lines", lines(order));
        view.putAll(money(order));
        return view;
    }

    // ---------------------------------------------------------------- staff API

    private void staff(HttpExchange ex, String method, String rest) throws IOException {
        if (rest.equals("orders") && method.equals("GET")) {
            listOrders(ex);
            return;
        }
        if (rest.startsWith("orders/")) {
            String[] parts = rest.substring("orders/".length()).split("/");
            String number = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            RepairOrder order = ctx.orders().findByNumber(number)
                    .orElseThrow(() -> new EntityNotFoundException("Order " + number + " does not exist."));
            if (parts.length == 1 && method.equals("GET")) {
                json(ex, 200, staffDetails(order));
                return;
            }
            if (parts.length == 2 && parts[1].equals("status") && method.equals("POST")) {
                changeStatus(ex, order);
                return;
            }
        }
        json(ex, 404, error("Not found"));
    }

    private void listOrders(HttpExchange ex) throws IOException {
        Map<String, String> query = parseForm(ex.getRequestURI().getRawQuery());
        OrderStatus status = parseStatus(query.get("status"));
        List<RepairOrder> found = ctx.orders().search(query.get("q"), status, null, null);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            counts.put(s.name(), 0);
        }
        ctx.orders().findAll().forEach(o -> counts.merge(o.getStatus().name(), 1, Integer::sum));
        List<Map<String, Object>> rows = found.stream().map(this::staffRow).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orders", rows);
        body.put("counts", counts);
        json(ex, 200, body);
    }

    private Map<String, Object> staffRow(RepairOrder o) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("orderNumber", o.getOrderNumber());
        row.put("status", o.getStatus());
        row.put("customer", o.getCustomerName());
        row.put("vehicle", o.getVehicleLabel());
        row.put("mechanic", o.getMechanicName());
        row.put("problem", o.getProblem());
        row.put("createdAt", o.getCreatedAt());
        row.put("plannedDate", o.getPlannedDate());
        row.putAll(money(o));
        return row;
    }

    private Map<String, Object> staffDetails(RepairOrder o) {
        Map<String, Object> view = staffRow(o);
        view.put("customerPhone", ctx.customers().get(o.getCustomerId()).getPhone());
        view.put("diagnosis", o.getDiagnosis());
        view.put("notes", o.getNotes());
        view.put("completedAt", o.getCompletedAt());
        view.put("allowedStatuses", o.getStatus().nextStatuses());
        view.put("history", history(o));
        view.put("lines", lines(o));
        view.put("payments", ctx.payments().historyOf(o.getId()).stream().map(this::payment).toList());
        return view;
    }

    private void changeStatus(HttpExchange ex, RepairOrder order) throws IOException {
        if (!"GarageFlow".equals(ex.getRequestHeaders().getFirst("X-Requested-With"))) {
            json(ex, 403, error("Missing X-Requested-With header"));
            return;
        }
        Map<String, String> form = parseForm(new String(readLimited(ex.getRequestBody()), StandardCharsets.UTF_8));
        OrderStatus target = parseStatus(form.get("status"));
        if (target == null) {
            throw new ValidationException("Choose a status.");
        }
        RepairOrder updated = ctx.orders().changeStatus(order.getId(), target);
        LOG.info("Order " + updated.getOrderNumber() + " moved to " + target + " via web");
        json(ex, 200, staffDetails(ctx.orders().get(updated.getId())));
    }

    // ---------------------------------------------------------------- shared views

    private List<Map<String, Object>> history(RepairOrder order) {
        return ctx.orders().historyOf(order.getId()).stream().map((StatusChange c) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("status", c.status());
            item.put("at", c.changedAt());
            return item;
        }).toList();
    }

    private List<Map<String, Object>> lines(RepairOrder order) {
        return ctx.orders().tasksOf(order.getId()).stream().map((RepairTask t) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", t.getType());
            item.put("description", t.getDescription());
            item.put("quantity", t.getQuantity());
            item.put("unitPrice", t.getUnitPrice());
            item.put("total", t.lineTotal());
            return item;
        }).toList();
    }

    private Map<String, Object> payment(Payment p) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("amount", p.getAmount());
        item.put("paidAt", p.getPaidAt());
        item.put("method", p.getMethod());
        return item;
    }

    private Map<String, Object> money(RepairOrder o) {
        PaymentService.Summary s = PaymentService.summarize(o);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("currency", AppConfig.CURRENCY_SYMBOL);
        m.put("total", s.total());
        m.put("paid", s.paid());
        m.put("balance", s.balance());
        m.put("paymentStatus", s.status());
        return m;
    }

    // ---------------------------------------------------------------- HTTP helpers

    private boolean authorized(HttpExchange ex) throws IOException {
        String header = ex.getRequestHeaders().getFirst("Authorization");
        if (header != null && header.regionMatches(true, 0, "Basic ", 0, 6)) {
            try {
                String decoded = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
                int colon = decoded.indexOf(':');
                if (colon > 0 && same(decoded.substring(0, colon), config.staffUser())
                        && same(decoded.substring(colon + 1), config.staffPassword())) {
                    return true;
                }
            } catch (IllegalArgumentException e) {
                // malformed header: treated as not authorized
            }
        }
        ex.getResponseHeaders().set("WWW-Authenticate", "Basic realm=\"" + STAFF_REALM + "\", charset=\"UTF-8\"");
        json(ex, 401, error("Authentication required"));
        return false;
    }

    private static boolean same(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private boolean tooManyFailures(String ip) {
        Deque<Long> times = failures.get(ip);
        if (times == null) {
            return false;
        }
        synchronized (times) {
            prune(times);
            return times.size() >= MAX_FAILURES;
        }
    }

    private void recordFailure(String ip) {
        Deque<Long> times = failures.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (times) {
            prune(times);
            times.addLast(System.currentTimeMillis());
        }
    }

    private static void prune(Deque<Long> times) {
        long limit = System.currentTimeMillis() - FAILURE_WINDOW_MS;
        while (!times.isEmpty() && times.peekFirst() < limit) {
            times.removeFirst();
        }
    }

    private void page(HttpExchange ex, String method, String name) throws IOException {
        if (!method.equals("GET") && !method.equals("HEAD")) {
            json(ex, 405, error("Method not allowed"));
            return;
        }
        byte[] body;
        try (InputStream in = WebServer.class.getResourceAsStream("/web/" + name)) {
            if (in == null) {
                json(ex, 404, error("Page missing from the build"));
                return;
            }
            body = in.readAllBytes();
        }
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.sendResponseHeaders(200, method.equals("HEAD") ? -1 : body.length);
        if (!method.equals("HEAD")) {
            ex.getResponseBody().write(body);
        }
    }

    private void json(HttpExchange ex, int code, Object body) throws IOException {
        byte[] bytes = JsonWriter.toJson(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, bytes.length);
        ex.getResponseBody().write(bytes);
    }

    private static void addSecurityHeaders(HttpExchange ex) {
        var h = ex.getResponseHeaders();
        h.set("X-Content-Type-Options", "nosniff");
        h.set("X-Frame-Options", "DENY");
        h.set("Referrer-Policy", "no-referrer");
        h.set("Content-Security-Policy",
                "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; form-action 'none'");
    }

    private static Map<String, Object> error(String message) {
        return Map.of("error", message);
    }

    private static OrderStatus parseStatus(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return OrderStatus.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Unknown status: " + text);
        }
    }

    private static String digits(String text) {
        return text == null ? "" : text.replaceAll("\\D", "");
    }

    private static byte[] readLimited(InputStream in) throws IOException {
        byte[] data = in.readNBytes(16 * 1024 + 1);
        if (data.length > 16 * 1024) {
            throw new ValidationException("Request body too large.");
        }
        return data;
    }

    static Map<String, String> parseForm(String raw) {
        Map<String, String> result = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String key = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            result.put(URLDecoder.decode(key, StandardCharsets.UTF_8), URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return result;
    }
}
