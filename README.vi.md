<p align="center">
  <img src="docs/banner.jpg" alt="BBS Crowd">
</p>

<p align="center">
  <b>Lấp đầy phim BBS của bạn bằng người đi lại, nói chuyện và hoảng loạn. Không cần keyframe từng người.</b>
</p>

<p align="center">
  <a href="https://github.com/krohski2007/BBS-Crowd/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/krohski2007/BBS-Crowd/build.yml?branch=main&style=for-the-badge&label=build&color=10c9a4&labelColor=0b1416" alt="Build"></a>
  <img src="https://img.shields.io/badge/minecraft-1.20.1-10c9a4?style=for-the-badge&labelColor=0b1416" alt="Minecraft 1.20.1">
  <img src="https://img.shields.io/badge/loader-fabric-10c9a4?style=for-the-badge&labelColor=0b1416" alt="Fabric">
  <a href="https://github.com/Wemppy4/bbs-fs"><img src="https://img.shields.io/badge/cần-BBS_FS_2.7-10c9a4?style=for-the-badge&labelColor=0b1416" alt="Cần BBS FS 2.7"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-10c9a4?style=for-the-badge&labelColor=0b1416" alt="Giấy phép MIT"></a>
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Tiếng Việt</b>
  &nbsp;|&nbsp; <a href="#tải-về">Tải về</a> · <a href="#bắt-đầu-nhanh">Bắt đầu nhanh</a> · <a href="docs/GUIDE.vi.md">Hướng dẫn đầy đủ</a> · <a href="https://github.com/krohski2007/BBS-Crowd/issues">Báo lỗi</a>
</p>

<p align="center">
  <img src="docs/media/street.webp" width="800" alt="Đám đông đi lại và nói chuyện trên phố">
</p>

> [!WARNING]
> **Đây là bản thử nghiệm.** Mod đã chạy được nhưng chưa có phim thật nào làm bằng nó. Hãy sao lưu film trước khi thử.

## Mod này làm gì

BBS Crowd là addon cho [BBS FS](https://github.com/Wemppy4/bbs-fs). Cả đám đông chỉ là **một replay** trong film: chọn nó, vẽ đường đi, và người ta bắt đầu sinh hoạt ở đó.

<table>
  <tr>
    <td width="50%"><img src="docs/media/panic.webp" alt="Mọi người bỏ chạy khỏi vụ nổ"></td>
    <td width="50%"><img src="docs/media/gather.webp" alt="Mọi người tụ tập quanh sân khấu"></td>
  </tr>
  <tr>
    <td align="center"><b>Hoảng loạn</b><br>Bật nguy hiểm đúng lúc là ai cũng bỏ chạy</td>
    <td align="center"><b>Tụ tập</b><br>Một keyframe là cả đám kéo tới xem</td>
  </tr>
</table>

- **Đường cong** đi qua các điểm, di chuyển điểm bằng gizmo hoặc keyframe
- **Các vùng** để NPC ở trong, đi vòng qua, tụ tập, hoặc bỏ chạy
- **Model của bạn.** NPC dùng được mọi form của BBS, và bạn chọn animation cho đứng, đi, chạy, nói chuyện, hoảng loạn, đứng xem
- **Tự sinh hoạt:** dừng lại tám chuyện, nhìn quanh, đi tiếp, né nhau
- **Biết mặt đất:** đứng trên block, bước lên bậc, không đi xuyên tường
- **Keyframe được** chạy, tụ tập, hoảng loạn, số NPC và mọi tốc độ
- **Lần nào cũng y hệt** khi tua hay xuất video. Đổi seed là ra đám đông khác

Các đoạn phim trên trang này được xuất bằng chính BBS. Thị trấn và dân làng chỉ dùng để demo.

## Tải về

Cần Minecraft **1.20.1**, Fabric, Fabric API và **BBS FS 2.7**. Không dùng được với BBS CML hay bản BBS gốc.

1. Mở [các bản build mới nhất](https://github.com/krohski2007/BBS-Crowd/actions/workflows/build.yml?query=branch%3Amain+is%3Asuccess) và bấm vào bản trên cùng. Phải đăng nhập GitHub
2. Kéo xuống mục **Artifacts** và tải **bbs-crowd**
3. Giải nén rồi bỏ file `.jar` vào thư mục `mods`

## Bắt đầu nhanh

1. **Thêm một replay** vào film, bấm *Chọn* rồi lấy *Phố đi bộ*, *Quảng trường* hoặc *Khán giả* trong mục *Đám đông*
2. Bấm *Chỉnh sửa* và mở tab **Model**. Bấm `+` cho mỗi model bạn muốn có trong đám đông. Animation nào tên có `walk`, `run`… sẽ được tự nhận
3. Mở tab **Đường đi và vùng**, thêm điểm và box, rồi bấm vào chúng trong khung xem trước để di chuyển

<p align="center">
  <img src="docs/media/places-vi.webp" width="800" alt="Tab Đường đi và vùng">
</p>

**Muốn có vụ nổ:** bấm *Thêm nguy hiểm*, tắt mục *Bật* của nó, rồi keyframe `enabled` bật lên đúng lúc nổ.

[Hướng dẫn đầy đủ](docs/GUIDE.vi.md) giải thích từng mục cài đặt, có hình.

## Cần biết

- Mỗi NPC là một model đầy đủ, nên 100 NPC nặng như 100 replay. Bị lag thì giảm *Số NPC* hoặc *Khoảng cách hiển thị*
- NPC chỉ bám mặt đất khi ở trong film. Bảng chỉnh form luôn hiện sàn phẳng
- NPC không tự tìm đường vòng qua nhà cửa. Hãy vẽ đường ở chỗ bạn muốn chúng đi
- Mod chạy được chung với Sodium và Iris. Chưa thử với shader pack

## Tác giả

Làm bởi [krohski](https://github.com/krohski2007), code do Claude viết. Dựa trên [BBS FS](https://github.com/Wemppy4/bbs-fs) của Wemppy4 và mod BBS của McHorse.

Phát hành theo [giấy phép MIT](LICENSE). Cách tự build nằm trong [README tiếng Anh](README.md#for-developers).
