package com.gymmanagement.api.chat.controller;

import com.gymmanagement.api.chat.service.AppGuideService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;

@RestController
@RequestMapping("/api/v1/chatbot")
public class AppGuideController {
    public record Question(String message, java.util.List<AppGuideService.HistoryItem> history) {}
    private final AppGuideService guide;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private record Window(long minute, int count) {}
    public AppGuideController(AppGuideService guide) { this.guide = guide; }

    @PostMapping("/messages")
    public AppGuideService.Reply answer(@RequestBody Question request, Authentication auth, HttpServletRequest http) {
        String identity = auth != null && auth.isAuthenticated() ? auth.getName() : http.getRemoteAddr();
        long minute = Instant.now().getEpochSecond() / 60;
        if (windows.size() > 10000) windows.entrySet().removeIf(entry -> entry.getValue().minute < minute);
        Window window = windows.compute(identity, (key, old) -> old == null || old.minute != minute
                ? new Window(minute, 1) : new Window(minute, old.count + 1));
        if (window.count > (role(auth).equals("GUEST") ? 10 : 30))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Vui lòng thử lại sau");
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return guide.answer(request.message(), role(auth), request.history());
    }

    @GetMapping("/suggestions")
    public List<String> suggestions(Authentication auth) { return guide.suggestions(role(auth)); }

    private String role(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return "GUEST";
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MEMBER"))
                ? "MEMBER" : "UNSUPPORTED";
    }
}
