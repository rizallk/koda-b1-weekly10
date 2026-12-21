# KodaDesk — Helpdesk Management System

## Application Overview

KodaDesk merupakan aplikasi backend Helpdesk Management System berbasis Java 25, Spring Boot 4.2, PostgreSQL, Spring Data JPA, Flyway, Spring Security (OAuth2 Resource Server JWT), dan OpenAPI/Swagger UI untuk mengelola laporan permasalahan serta permintaan layanan internal secara terpusat.

## Business Flow

1. **Requester** membuat tiket dengan memilih kategori layanan aktif. Sistem otomatis membuat nomor tiket unik (`TKT-YYYY-XXXXXXXX`), menetapkan `support_team` berdasarkan kategori, status awal `OPEN`, dan `assignee` kosong.
2. **Supervisor** pada support team terkait menugaskan atau mengganti agent aktif anggota tim (`ASSIGNED`/`REASSIGNED`). Status tetap `OPEN`.
3. **Assigned Agent** menjalankan workflow: `OPEN -> IN_PROGRESS` (Start), `IN_PROGRESS -> PENDING` (Hold, wajib `pendingReason`), `PENDING -> IN_PROGRESS` (Continue), dan `IN_PROGRESS -> RESOLVED` (Resolve, wajib `resolutionSummary`).
4. **Requester** dapat membuka kembali (`RESOLVED -> IN_PROGRESS`) atau mengonfirmasi penyelesaian (`RESOLVED -> CLOSED`).
5. Pembatalan (`CANCELLED`) diizinkan untuk `OPEN` (Requester pemilik atau Supervisor tim) dan `IN_PROGRESS` (Supervisor tim).
6. Setiap pembuatan, assignment, dan transisi status dicatat secara atomik pada `ticket_histories` (`Propagation.MANDATORY`) dan dilindungi Optimistic Locking (`@Version`).

## Features

- JWT Stateless Authentication (validasi signature, issuer, audience, expiration) & RBAC
- User, Role, Support Team, Support Team Member, dan Category Management (ADMIN) dengan aktivasi/deaktivasi & proteksi penghapusan relasi
- Automatic Ticket Routing, Lifecycle Validation, Optimistic Locking (`409 Conflict`), Audit Trail JSONB
- Public Reply & Internal Note dengan pembatasan visibilitas sesuai ownership & team membership
- Secure File Upload/Download (validasi ekstensi, Apache Tika magic bytes, ImageIO/OOXML, checksum SHA-256, storage di luar public resources)
- Database Filtering, Sorting, Pagination (`Specification` + `@EntityGraph`), Status Summary, dan CSV Export (anti Formula Injection)
- OpenAPI/Swagger UI dengan Bearer JWT, Actuator Health (`fileStorage` indicator), Correlation ID MDC, Security Headers, CORS ketat

## Role & Permission

| Role         | Hak Akses Utama                                                                                                                                      |
| :----------- | :--------------------------------------------------------------------------------------------------------------------------------------------------- |
| `REQUESTER`  | Membuat tiket, melihat/komentar publik/lampiran tiket miliknya, `reopen`, `confirm`, `cancel` (saat `OPEN`), ringkasan & export tiket miliknya.      |
| `AGENT`      | Melihat tiket tim/yang ditugaskan, internal note & lampiran internal timnya, `start`, `hold`, `continue`, `resolve` tiket yang ditugaskan kepadanya. |
| `SUPERVISOR` | Mengelola tiket timnya, `assign`/`reassign` agent aktif dalam tim, `cancel` tiket tim (`OPEN`/`IN_PROGRESS`), ringkasan & export timnya.   |
| `ADMIN`      | Mengelola User, Role, Support Team, Member, Category; akses baca penuh ke tiket & laporan.                                                           |

_Catatan:_ `GET /api/v1/tickets` menampilkan tiket dalam scope gabungan (`requester OR assignee OR activeTeams`), sedangkan `GET /api/v1/tickets/summary` menghitung beban kerja spesifik per role (ADMIN: semua, SUPERVISOR: tim aktif, AGENT: assigned, REQUESTER: miliknya).

## Project Structure

Ringkasan package utama di `src/main/java/com/koda/kodadesk/`:

- `category/` — CRUD & status kategori layanan
- `team/` — Support team & membership
- `user/` — Autentikasi JWT, user, role, `CurrentUserService`
- `ticket/` — Core tiket, `comment/`, `attachment/`, `history/`, `config/`
- `storage/` — Validasi file, local filesystem storage, health indicator
- `report/` — Ekspor CSV dengan sanitasi formula injection
- `config/` — `SecurityConfig`, `JwtProperties`, `CorsProperties`, `OpenApiConfiguration`, `WebMvcConfiguration`
- `common/` & `exception/` — Filter (`CorrelationIdFilter`, `SecurityHeadersFilter`, `RequestLoggingFilter`), interceptor, AOP timing, `GlobalExceptionHandler`

## Database Configuration

- Migrasi skema & master data wajib: `src/main/resources/db/migration/V1..V5`
- Sample data development (hanya aktif pada profile `dev`): `src/main/resources/db/dev-migration/R__01..R__03`
- Mode Hibernate: `ddl-auto: validate` dan `open-in-view: false`
- Pastikan `R__01_seed_dev_users_and_roles.sql` menggunakan hash Argon2id yang sesuai dengan `Argon2PasswordEncoder` dan password akun uji lokal Anda.

### Setup PostgreSQL Lokal

1. Salin `.env.example` menjadi `.env`, isi `DB_USERNAME` dan `DB_PASSWORD`.
2. Jalankan PostgreSQL (contoh via Docker): `docker compose up -d`
3. Verifikasi database kosong `kodadesk` tersedia di port `5433` (Flyway otomatis membuat tabel saat aplikasi dijalankan).

## How to Run

```bash
./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Akses Swagger UI: `http://localhost:9098/swagger-ui.html` (klik **Authorize**, tempel `accessToken` dari `POST /api/v1/auth/login`).
File REST Client tersedia di `src/main/resources/http/*.http`.

## How to Test

```bash
./mvnw test
```

## Verification Results (Isi dari Hasil Eksekusi Lokal)

- **Automated Testing:**
![alt text](image.png)
- **Concurrency Testing (`TicketConcurrencyIntegrationTest`):**
![alt text](image-1.png)
- **Database Query Evaluation:** 
![alt text](image-2.png)
#
```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT t.id, t.ticket_number, t.title, t.status, t.priority, t.created_at,
       r.username, c.name, st.name, a.username
FROM tickets t
JOIN users r ON r.id = t.requester_id
JOIN categories c ON c.id = t.category_id
JOIN support_teams st ON st.id = t.support_team_id
LEFT JOIN users a ON a.id = t.assignee_id
WHERE t.support_team_id = 1 AND t.status = 'OPEN'
ORDER BY t.created_at DESC
LIMIT 10;
```
```json
[
 {
  "QUERY PLAN": "Limit  (cost=0.71..41.53 rows=1 width=1300) (actual time=6.971..7.491 rows=2.00 loops=1)"
 },
 {
  "QUERY PLAN": "  Buffers: shared hit=18 dirtied=1"
 },
 {
  "QUERY PLAN": "  ->  Nested Loop Left Join  (cost=0.71..41.53 rows=1 width=1300) (actual time=6.888..7.407 rows=2.00 loops=1)"
 },
 {
  "QUERY PLAN": "        Buffers: shared hit=18 dirtied=1"
 },
 {
  "QUERY PLAN": "        ->  Nested Loop  (cost=0.57..33.05 rows=1 width=1190) (actual time=6.868..7.385 rows=2.00 loops=1)"
 },
 {
  "QUERY PLAN": "              Buffers: shared hit=18 dirtied=1"
 },
 {
  "QUERY PLAN": "              ->  Nested Loop  (cost=0.43..24.88 rows=1 width=980) (actual time=5.351..5.856 rows=2.00 loops=1)"
 },
 {
  "QUERY PLAN": "                    Buffers: shared hit=11 dirtied=1"
 },
 {
  "QUERY PLAN": "                    ->  Nested Loop  (cost=0.28..16.63 rows=1 width=770) (actual time=3.372..3.869 rows=2.00 loops=1)"
 },
 {
  "QUERY PLAN": "                          Buffers: shared hit=7 dirtied=1"
 },
 {
  "QUERY PLAN": "                          ->  Index Scan using idx_tickets_status_created_at on tickets t  (cost=0.14..8.16 rows=1 width=660) (actual time=1.335..1.812 rows=2.00 loops=1)"
 },
 {
  "QUERY PLAN": "                                Index Cond: ((status)::text = 'OPEN'::text)"
 },
 {
  "QUERY PLAN": "                                Filter: (support_team_id = 1)"
 },
 {
  "QUERY PLAN": "                                Index Searches: 1"
 },
 {
  "QUERY PLAN": "                                Buffers: shared hit=3 dirtied=1"
 },
 {
  "QUERY PLAN": "                          ->  Index Scan using users_pkey on users r  (cost=0.14..8.16 rows=1 width=126) (actual time=0.997..0.997 rows=1.00 loops=2)"
 },
 {
  "QUERY PLAN": "                                Index Cond: (id = t.requester_id)"
 },
 {
  "QUERY PLAN": "                                Index Searches: 2"
 },
 {
  "QUERY PLAN": "                                Buffers: shared hit=4"
 },
 {
  "QUERY PLAN": "                    ->  Index Scan using categories_pkey on categories c  (cost=0.14..8.16 rows=1 width=226) (actual time=0.985..0.985 rows=1.00 loops=2)"
 },
 {
  "QUERY PLAN": "                          Index Cond: (id = t.category_id)"
 },
 {
  "QUERY PLAN": "                          Index Searches: 2"
 },
 {
  "QUERY PLAN": "                          Buffers: shared hit=4"
 },
 {
  "QUERY PLAN": "              ->  Index Scan using support_teams_pkey on support_teams st  (cost=0.14..8.16 rows=1 width=226) (actual time=0.757..0.757 rows=1.00 loops=2)"
 },
 {
  "QUERY PLAN": "                    Index Cond: (id = 1)"
 },
 {
  "QUERY PLAN": "                    Index Searches: 2"
 },
 {
  "QUERY PLAN": "                    Buffers: shared hit=7"
 },
 {
  "QUERY PLAN": "        ->  Index Scan using users_pkey on users a  (cost=0.14..8.16 rows=1 width=126) (actual time=0.005..0.005 rows=0.00 loops=2)"
 },
 {
  "QUERY PLAN": "              Index Cond: (id = t.assignee_id)"
 },
 {
  "QUERY PLAN": "              Index Searches: 0"
 },
 {
  "QUERY PLAN": "Planning:"
 },
 {
  "QUERY PLAN": "  Buffers: shared hit=571"
 },
 {
  "QUERY PLAN": "Planning Time: 35.271 ms"
 },
 {
  "QUERY PLAN": "Execution Time: 8.502 ms"
 }
]
```

#

```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT status, COUNT(id)
FROM tickets
WHERE support_team_id IN (1, 2)
GROUP BY status;
```
```json
[
 {
  "QUERY PLAN": "GroupAggregate  (cost=9.51..9.54 rows=2 width=66) (actual time=3.065..3.072 rows=3.00 loops=1)"
 },
 {
  "QUERY PLAN": "  Group Key: status"
 },
 {
  "QUERY PLAN": "  Buffers: shared hit=5"
 },
 {
  "QUERY PLAN": "  ->  Sort  (cost=9.51..9.51 rows=2 width=66) (actual time=3.036..3.041 rows=4.00 loops=1)"
 },
 {
  "QUERY PLAN": "        Sort Key: status"
 },
 {
  "QUERY PLAN": "        Sort Method: quicksort  Memory: 25kB"
 },
 {
  "QUERY PLAN": "        Buffers: shared hit=5"
 },
 {
  "QUERY PLAN": "        ->  Bitmap Heap Scan on tickets  (cost=4.16..9.50 rows=2 width=66) (actual time=1.845..1.851 rows=4.00 loops=1)"
 },
 {
  "QUERY PLAN": "              Recheck Cond: (support_team_id = ANY ('{1,2}'::bigint[]))"
 },
 {
  "QUERY PLAN": "              Heap Blocks: exact=1"
 },
 {
  "QUERY PLAN": "              Buffers: shared hit=2"
 },
 {
  "QUERY PLAN": "              ->  Bitmap Index Scan on idx_tickets_support_team_status  (cost=0.00..4.16 rows=2 width=0) (actual time=1.549..1.550 rows=8.00 loops=1)"
 },
 {
  "QUERY PLAN": "                    Index Cond: (support_team_id = ANY ('{1,2}'::bigint[]))"
 },
 {
  "QUERY PLAN": "                    Index Searches: 1"
 },
 {
  "QUERY PLAN": "                    Buffers: shared hit=1"
 },
 {
  "QUERY PLAN": "Planning:"
 },
 {
  "QUERY PLAN": "  Buffers: shared hit=300"
 },
 {
  "QUERY PLAN": "Planning Time: 13.138 ms"
 },
 {
  "QUERY PLAN": "Execution Time: 4.014 ms"
 }
]
```