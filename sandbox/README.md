# LTM-2026 Sandbox — máy chấm offline

Máy chấm cục bộ cho đề thi thực hành Lập trình mạng (PTIT), mô phỏng máy thi
`36.50.135.242`. Nó **không đọc code của bạn** — chỉ làm hai việc:

1. **Sinh một bộ input random mỗi lần bạn gọi `request*`** → không hard-code được đáp án.
2. **Đọc gói tin bạn nộp về và đối chiếu** với đáp án chuẩn của đúng bộ input vừa phát.

Nộp lại đáp án của lần request trước luôn bị `WA`, vì đề đang mở đã là bộ dữ liệu mới.

## Chạy

```powershell
cd sandbox
.\run.ps1                            # menu; mặc định đề thi random, 60 phút
```

Nếu PowerShell báo **"running scripts is disabled on this system"** — đó là
`ExecutionPolicy` mặc định (`Restricted`) trên Windows Home, không phải lỗi script.
Chọn một trong hai:

```powershell
.\run.cmd                            # wrapper .cmd, không cần đổi cài đặt gì
```

```powershell
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned   # mở khoá 1 lần, không cần admin
```

`CurrentUser` chỉ áp dụng cho tài khoản của bạn, không hạ bảo mật toàn máy.

```bash
cd sandbox
./run.sh                             # Git Bash / WSL / Linux
```

Launcher tự tìm JDK (`JAVA_HOME` → `PATH` → `~/.jdks` → `Program Files\Java`),
tự biên dịch khi source đổi, rồi chạy.

### Tham số

| Tham số | Ý nghĩa |
|---|---|
| `--mode=exam` | **mặc định** — 3 TCP (3 dạng khác nhau) + 1 UDP + 1 RMI + 1 SOAP |
| `--mode=proto --proto=TCP` | mở cả 12 đề của một protocol (`TCP`/`UDP`/`RMI`/`WS`) |
| `--mode=one --q=TB01SUMD` | đúng 1 bài (theo qCode hoặc số thứ tự) |
| `--mode=all` | mở toàn bộ 48 đề |
| `--minutes=60` | thời gian treo |
| `--ws-port=8080` | port HTTP cho SOAP |
| `--paper-out=FILE` | ghi bảng mã đề của phiên ra file TSV |
| `--list` | in danh mục 48 đề rồi thoát (mã danh mục, không phải qCode) |
| `--selftest` | kiểm tra cả 48 generator, không mở cổng |
| `--seed=123` | cố định random — **chỉ để debug**, thi thật không dùng |

Khi đang treo: `Enter` = bảng điểm, `d` = in lại đề, `q` = dừng hẳn.

## Trong bài làm của bạn

Chỉ cần đổi **host**, **giữ nguyên port**:

```java
static final String HOST = "localhost";   // thay cho "36.50.135.242"
```

`studentCode` dùng mã nào cũng được; `qCode` phải copy nguyên văn từ đề đang mở.

## Mã đề (qCode) — random mỗi phiên

Mỗi lần mở sandbox, **mỗi bài được phát một `qCode` mới**: 8 ký tự chữ + số, có hoa
có thường, đúng định dạng máy thi thật (`0ZMKlDMc`, `Dh5hji6S`, …). Vì vậy không thể
để sẵn file bài làm gắn cứng một mã, mà phải đọc đề và copy mã của phiên đang chạy.

```
  [7] Dfo8vuwb   TCP Socket  /  tcp_object      <- Dfo8vuwb la qCode cua phien nay
```

- Mã **phân biệt chữ hoa/thường**, như máy thi. Gõ sai case thì bị từ chối, nhưng
  console sandbox in rõ mã đúng để bạn khỏi mất thời gian.
- Mã của phiên trước, hoặc mã danh mục (`TB01SUMD`), đều bị từ chối.
- Mã trong `--list` là **mã danh mục**, chỉ dùng cho `--q=` và để tra cứu — không
  bao giờ được phát cho thi sinh.
- `--paper-out=FILE` ghi bảng mã của phiên ra file TSV
  (`maDanhMuc  qCode  dang  port  tenBai`) để copy nhanh hoặc cho script đọc.
  File chỉ chứa mã, không chứa input hay đáp án.
- Bảng điểm có cả hai cột `qCode` và `ma dm`, nên sau khi hết giờ bạn tra lại được
  bài nào là bài nào trong danh mục.

## Cổng — giữ đúng như máy thi

| Protocol | Port | Luồng |
|---|---|---|
| TCP | 2206 | `InputStream` / `OutputStream` (byte thô, không framing) |
| TCP | 2207 | `DataInputStream` / `DataOutputStream` |
| TCP | 2208 | `BufferedReader` / `BufferedWriter` (theo dòng) |
| TCP | 2209 | `ObjectInputStream` / `ObjectOutputStream` |
| TCP | 2210 | `GZIPInputStream` / `GZIPOutputStream` (syncFlush) |
| TCP | 2211 | `SocketChannel`, frame = 4 byte length + payload |
| UDP | 2207 | dữ liệu số, text `requestId;data` |
| UDP | 2208 | chuỗi, text `requestId;data` |
| UDP | 2209 | 8 byte `requestId` + object serialize |
| RMI | 1099 | `RMIDataService` `RMICharacterService` `RMIByteService` `RMIObjectService` |
| SOAP | 8080 | `/DataService` `/CharacterService` `/ObjectService` |

## Giao thức

**TCP** — gửi `studentCode;qCode` → nhận dữ liệu → gửi đáp án. Mỗi kết nối là một bộ input riêng.

**UDP** — gửi `;studentCode;qCode` → nhận `requestId;data` (dạng object: 8 byte `requestId`
+ object) → gửi `requestId;answer`. **Phải kèm lại `requestId`**, nếu không sandbox
không biết đang chấm bộ dữ liệu nào.

**RMI** — `LocateRegistry.getRegistry("localhost")`, `lookup(...)`, gọi `request*` rồi `submit*`.
Interface dùng lại chính file trong `code/RMI/`.

**SOAP** — JDK 26 đã bỏ JAX-WS nên sandbox tự dựng SOAP 1.1 document/literal trên
`com.sun.net.httpserver`, kèm WSDL sinh sẵn:

```
http://localhost:8080/DataService?wsdl
http://localhost:8080/CharacterService?wsdl
http://localhost:8080/ObjectService?wsdl
```

Chạy `wsimport` hoặc IntelliJ *Generate Java code from WSDL* để có `DataService`,
`getSoapDataServicePort()`, `EmployeeY`, … đúng như bài làm trong `code/WS/` đang gọi.
Hoặc gọi SOAP thẳng bằng `java.net.http.HttpClient` nếu không muốn sinh stub.

## Hai cái bẫy đã gặp thật

**GZIP (port 2210)** — **đừng** bọc `BufferedReader` quanh `GZIPInputStream`.
Luồng syncFlush chưa có trailer nên `InflaterInputStream.available()` luôn trả `1`;
`StreamDecoder` của `InputStreamReader` đọc quá phần dữ liệu và ăn ngay
`EOFException: Unexpected end of ZLIB input stream`. Đọc thô bằng `gin.read(byte[])`
— đúng cách các client mẫu trong repo đang làm.

**Object (port 2209)** — client mẫu mở `ObjectInputStream` **trước**, nên nó đang chờ
header của phía server. Sandbox vì vậy tạo `ObjectOutputStream` + `flush()` trước khi đọc.
Nếu bạn tự viết server, giữ đúng thứ tự này kẻo deadlock.

## Thêm đề mới

Một đề = một entry trong `src/judge/Bank{Tcp,Udp,Rmi,Ws}.java`:

```java
new Problem("TB01SUMD", Flavor.TCP_BYTE, "tên bài", """
        đề bài nhiều dòng
        """,
        () -> {
            int[] a = Gen.ints(Gen.i(6, 14), -500, 500);   // input random
            long sum = 0;
            for (int v : a) sum += v;
            return new Task(Gen.join(a, "|"), String.valueOf(sum));  // payload, đáp án
        })
```

`Gen` là nguồn random (số, chuỗi, tên Việt, ngày, byte). So sánh đáp án do `Cmp` lo;
object thì so từng field qua `Reflect` nên thêm model mới không phải sửa gì.
Chạy `--selftest` sau khi thêm để chắc generator không nổ và kiểu payload đúng với dạng.

## Cổng bị chiếm

Chạy hai sandbox cùng lúc sẽ `BindException`. Sang cửa sổ cũ bấm `q` + Enter, hoặc:

```
netstat -ano | findstr ":2206 :2207 :2208 :2209 :2210 :2211 :1099 :8080"
taskkill /PID <pid> /F
```
