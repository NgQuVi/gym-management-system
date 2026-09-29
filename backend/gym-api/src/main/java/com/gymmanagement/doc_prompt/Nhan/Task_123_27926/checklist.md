# Checklist – Xác thực & Đăng xuất Admin

> **Phạm vi**: Backend API (`/api/v1/auth/**`) + Admin Web Panel (Thymeleaf – `/admin/**`)

---

## Tổng quan hiện trạng

| Chức năng | Trạng thái | Ghi chú |
|---|---|---|
| Xác thực Admin + cấp JWT | ✅ **ĐÃ CÓ** | `AuthService.login()` cấp access + refresh token; `AdminSecurityConfig` dùng form-login qua `GymApiAuthenticationProvider` gọi REST `/api/v1/auth/login`, kiểm tra role ADMIN/RECEPTIONIST, lưu token vào `GymApiPrincipal` trong session |
| Phân quyền Admin | ✅ **ĐÃ CÓ** | `AdminSecurityConfig`: `.requestMatchers("/admin/**").hasRole("ADMIN")`; `HomeController` điều hướng `/admin` hoặc `/staff` theo role |
| Đăng xuất Admin Web (xóa session + redirect `/login`) | ✅ **ĐÃ CÓ** | `AdminSecurityConfig.logout()`: `invalidateHttpSession(true)`, `clearAuthentication(true)`, `deleteCookies("JSESSIONID")`, redirect `/login?logout` |
| **Logout REST API** (endpoint `/api/v1/auth/logout` cho mobile/SPA – hủy refresh token phía server) | ✅ **ĐÃ HOÀN THÀNH** | Đã thêm `POST /api/v1/auth/logout` trong `AuthController`, logic revoke trong `AuthService.logout()` |
| **Lưu refresh token vào DB + Token rotation** | ✅ **ĐÃ HOÀN THÀNH** | `AuthService.login()` lưu hash token vào `refresh_tokens`; `refresh()` revoke token cũ + tạo mới (rotation) |
| **Hủy (revoke) JWT access token phía server** | ⏭️ **TÙY CHỌN** | JWT stateless, access token TTL 15 phút. Có thể thêm blacklist nếu cần (Step 6) |
| **Hủy token khi đăng xuất Admin Web** (revoke token lưu trong `GymApiPrincipal`) | ✅ **ĐÃ HOÀN THÀNH** | `AdminTokenRevocationHandler` gọi REST API revoke khi admin logout |

---

## Các step cần thực hiện

### ✅ Step 1 – Tạo endpoint REST `POST /api/v1/auth/logout`

**Mục tiêu**: Cho phép client (mobile, SPA, admin panel) gửi refresh token lên server để server revoke token đó, đảm bảo token không thể dùng lại.

**Hướng dẫn thực hiện**:

1. **Tạo DTO request**: Tạo `LogoutRequest.java` trong package `com.gymmanagement.api.auth.dto`
   ```java
   // File: auth/dto/LogoutRequest.java
   public record LogoutRequest(
       @NotBlank String refreshToken
   ) {}
   ```

2. **Thêm method `logout()` trong `AuthService`**:
   - Nhận `refreshToken` từ request
   - Parse refresh token bằng `JwtService.parseAndValidate()` để lấy userId
   - Tìm `RefreshToken` entity trong DB theo `tokenHash` (cần hash token trước khi tìm)
   - Gọi `RefreshToken.revoke(Instant.now())` để đánh dấu token đã bị hủy
   - **Lưu ý**: Hiện tại `JwtService.generateRefreshToken()` chưa lưu token vào bảng `refresh_tokens`. Cần xem xét Step 2 trước.

3. **Thêm endpoint trong `AuthController`**:
   ```java
   @PostMapping("/logout")
   @SecurityRequirement(name = "bearerAuth")
   @Operation(summary = "Đăng xuất – hủy refresh token")
   public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
       authService.logout(request);
       return ResponseEntity.noContent().build();
   }
   ```

4. **Cập nhật `SecurityConfig`**: Thêm `/api/v1/auth/logout` vào danh sách `permitAll()` hoặc để `authenticated()` tùy thiết kế (nên yêu cầu authenticated).

---

### ✅ Step 2 – Lưu refresh token vào DB khi đăng nhập

**Mục tiêu**: Hiện tại `JwtService.generateRefreshToken()` chỉ tạo JWT string mà **KHÔNG lưu vào bảng `refresh_tokens`**. Entity `RefreshToken` và `RefreshTokenRepository` đã tồn tại nhưng chưa được sử dụng. Cần kết nối lại để hỗ trợ revoke.

**Hướng dẫn thực hiện**:

1. **Cập nhật `AuthService.login()`**:
   - Sau khi gọi `jwtService.generateRefreshToken(user)`, hash token (SHA-256) rồi lưu vào bảng `refresh_tokens`:
   ```java
   String rawRefreshToken = jwtService.generateRefreshToken(user);
   RefreshToken entity = new RefreshToken(
       user,
       hashToken(rawRefreshToken),    // SHA-256 hash
       Instant.now(),
       Instant.now().plusMillis(refreshExpirationMs),
       null   // deviceInfo – tùy chọn
   );
   refreshTokenRepository.save(entity);
   ```

2. **Tạo method `hashToken()` tiện ích** (trong `JwtService` hoặc utility class):
   ```java
   public static String hashToken(String token) {
       return Hex.toHexString(
           MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
   }
   ```

3. **Cập nhật `AuthService.refresh()`**: Khi refresh, revoke token cũ và tạo token mới (rotation):
   - Tìm `RefreshToken` cũ theo hash → revoke
   - Tạo refresh token mới, lưu DB

---

### ✅ Step 3 – Validate refresh token chống đã bị revoke

**Mục tiêu**: Khi client gọi `/api/v1/auth/refresh`, server cần kiểm tra refresh token đã bị revoke hay chưa (không chỉ kiểm tra JWT valid).

**Hướng dẫn thực hiện**:

1. **Cập nhật `AuthService.refresh()`**:
   - Sau khi `jwtService.parseAndValidate()` thành công, hash token và tìm trong DB:
   ```java
   String tokenHash = hashToken(request.refreshToken());
   RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
       .orElseThrow(() -> new AuthenticationFailedException("Refresh token không tồn tại"));
   if (!stored.isActiveAt(Instant.now())) {
       throw new AuthenticationFailedException("Refresh token đã bị hủy hoặc hết hạn");
   }
   ```
   - Revoke token cũ, tạo và lưu token mới (token rotation)

---

### ✅ Step 4 – Implement logout trong `AuthService`

**Mục tiêu**: Hoàn thiện logic logout bằng cách revoke refresh token trong DB.

**Hướng dẫn thực hiện**:

1. **Thêm method `logout()` vào `AuthService`**:
   ```java
   @Transactional
   public void logout(LogoutRequest request) {
       try {
           jwtService.parseAndValidate(request.refreshToken(), JwtService.REFRESH_TOKEN);
           String tokenHash = hashToken(request.refreshToken());
           refreshTokenRepository.findByTokenHash(tokenHash)
               .ifPresent(token -> token.revoke(Instant.now()));
       } catch (JwtException e) {
           // Token đã hết hạn hoặc không hợp lệ → coi như logout thành công
       }
   }
   ```

2. **Tùy chọn – Revoke toàn bộ token của user** (logout khỏi tất cả thiết bị):
   - Thêm method `revokeAllByUserId()` trong `RefreshTokenRepository`
   - Gọi khi cần force-logout

---

### ✅ Step 5 – Hủy token phía server khi Admin Web đăng xuất

**Mục tiêu**: Khi admin click "Đăng xuất" trên web panel, ngoài việc xóa session Spring, cần gọi REST API để revoke refresh token lưu trong `GymApiPrincipal`.

**Hướng dẫn thực hiện**:

1. **Tạo custom `LogoutHandler`** trong package `com.gymmanagement.api.admin.security`:
   ```java
   @Component
   public class AdminTokenRevocationHandler implements LogoutHandler {
       private final RestClient restClient;

       @Override
       public void logout(HttpServletRequest request,
                          HttpServletResponse response,
                          Authentication authentication) {
           if (authentication != null
                   && authentication.getPrincipal() instanceof GymApiPrincipal principal) {
               try {
                   restClient.post()
                       .uri("/api/v1/auth/logout")
                       .header(HttpHeaders.AUTHORIZATION, "Bearer " + principal.accessToken())
                       .contentType(MediaType.APPLICATION_JSON)
                       .body(Map.of("refreshToken", principal.refreshToken()))
                       .retrieve()
                       .toBodilessEntity();
               } catch (RestClientException ignored) {
                   // Best-effort: nếu API lỗi, vẫn cho logout web
               }
           }
       }
   }
   ```

2. **Đăng ký handler trong `AdminSecurityConfig`**:
   ```java
   .logout(logout -> logout
       .addLogoutHandler(adminTokenRevocationHandler)   // ← thêm dòng này
       .logoutSuccessUrl("/login?logout")
       .invalidateHttpSession(true)
       .clearAuthentication(true)
       .deleteCookies("JSESSIONID")
       .permitAll())
   ```

---

### Step 6 – (Tùy chọn nâng cao) Blacklist access token

**Mục tiêu**: Làm cho access token hết hiệu lực ngay lập tức khi logout (không cần đợi hết hạn 15 phút). Đây là tùy chọn, không bắt buộc vì access token có TTL ngắn.

**Hướng dẫn thực hiện**:

1. **Phương án A – In-memory cache (đơn giản)**:
   - Dùng `ConcurrentHashMap<String, Instant>` hoặc Caffeine Cache lưu JWT ID (`jti`) của các token bị hủy
   - Trong `JwtAuthenticationFilter`, kiểm tra `jti` có nằm trong blacklist không
   - Cache tự hết hạn theo TTL của access token (15 phút)

2. **Phương án B – Redis** (phù hợp khi có nhiều instance):
   - Lưu `jti` vào Redis với TTL = thời gian còn lại của token
   - Filter kiểm tra Redis trước khi chấp nhận token

3. **Cập nhật `JwtService.generate()`**: Thêm claim `jti` (JWT ID) vào token:
   ```java
   .id(UUID.randomUUID().toString())   // thêm vào Jwts.builder()
   ```

---

### Step 7 – Điều hướng về trang chào sau khi đăng xuất

**Mục tiêu**: Đảm bảo sau khi đăng xuất, user được điều hướng về trang chào (welcome page) thay vì chỉ trang login.

**Hướng dẫn thực hiện**:

1. **Nếu trang chào = trang `/login`** (hiện tại):
   - ✅ Đã có: `logoutSuccessUrl("/login?logout")` + template hiển thị thông báo "Bạn đã đăng xuất thành công"
   - Không cần thay đổi gì thêm

2. **Nếu muốn tạo trang chào riêng `/welcome`**:
   - Tạo template `welcome.html` với thông điệp chào mừng
   - Thêm route trong `HomeController`:
     ```java
     @GetMapping("/welcome")
     public String welcome() {
         return "welcome";
     }
     ```
   - Cập nhật `AdminSecurityConfig`:
     ```java
     .logoutSuccessUrl("/welcome")
     ```
   - Cập nhật `SecurityConfig` cho phép truy cập không cần auth:
     ```java
     .requestMatchers("/welcome").permitAll()
     ```

---

## Thứ tự thực hiện khuyến nghị

```
Step 2 (Lưu refresh token vào DB)
  ↓
Step 3 (Validate revoke khi refresh)
  ↓
Step 1 + Step 4 (Tạo endpoint + implement logout)
  ↓
Step 5 (Admin Web gọi API revoke khi logout)
  ↓
Step 7 (Điều hướng trang chào – nếu cần)
  ↓
Step 6 (Blacklist access token – tùy chọn)
```

---

## Tham chiếu file hiện có

| File | Vai trò |
|---|---|
| `auth/controller/AuthController.java` | REST controller – cần thêm endpoint `/logout` |
| `auth/service/AuthService.java` | Business logic – cần thêm method `logout()`, cập nhật `login()` và `refresh()` |
| `auth/entity/RefreshToken.java` | Entity đã có method `revoke()` – sẵn sàng sử dụng |
| `auth/repository/RefreshTokenRepository.java` | Repository đã có `findByTokenHash()`, `deleteByUserId()` |
| `shared/security/JwtService.java` | Tạo/validate JWT – cần thêm `jti` claim (nếu làm Step 6) |
| `shared/security/JwtAuthenticationFilter.java` | Filter xác thực – cần thêm kiểm tra blacklist (nếu làm Step 6) |
| `shared/security/SecurityConfig.java` | Config API security – cần update permitAll nếu cần |
| `admin/security/AdminSecurityConfig.java` | Config Admin Web – cần thêm `LogoutHandler` (Step 5) |
| `admin/security/GymApiPrincipal.java` | Lưu token trong session – đã có `accessToken()` và `refreshToken()` |
