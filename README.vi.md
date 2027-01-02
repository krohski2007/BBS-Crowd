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

BBS Crowd là addon cho [BBS FS](https://github.com/Wemppy4/bbs-fs). Cả đám đông, cả con đường đầy xe hay cả trận đánh chỉ là **một replay** trong film: chọn nó, vẽ đường đi, và người ta bắt đầu sinh hoạt ở đó. Có sẵn 34 mẫu để bắt đầu:

**Đám đông**

<table>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/street.png" width="84" alt=""><br><b>Phố đi bộ</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/rush.png" width="84" alt=""><br><b>Giờ cao điểm</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/evening.png" width="84" alt=""><br><b>Phố đêm</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/square.png" width="84" alt=""><br><b>Quảng trường</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/fans.png" width="84" alt=""><br><b>Người hâm mộ</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/audience.png" width="84" alt=""><br><b>Khán giả</b></td>
  </tr>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/hall.png" width="84" alt=""><br><b>Hành lang</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/queue.png" width="84" alt=""><br><b>Xếp hàng</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/parade.png" width="84" alt=""><br><b>Diễu hành</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/escape.png" width="84" alt=""><br><b>Tháo chạy</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/village.png" width="84" alt=""><br><b>Dân làng</b></td>
  </tr>
</table>

**Xe cộ, đánh nhau và rượt đuổi**

<table>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/road.png" width="84" alt=""><br><b>Đường phố</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/jam.png" width="84" alt=""><br><b>Kẹt xe</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/bikes.png" width="84" alt=""><br><b>Đường xe máy</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/highway.png" width="84" alt=""><br><b>Cao tốc</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/crossroads.png" width="84" alt=""><br><b>Ngã tư</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/bus_stop.png" width="84" alt=""><br><b>Trạm xe buýt</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/accident.png" width="84" alt=""><br><b>Tai nạn</b></td>
  </tr>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/battle.png" width="84" alt=""><br><b>Chiến trường</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/brawl.png" width="84" alt=""><br><b>Ẩu đả</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/duel.png" width="84" alt=""><br><b>Đấu tay đôi</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/shootout.png" width="84" alt=""><br><b>Đấu súng</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/chase.png" width="84" alt=""><br><b>Rượt bộ</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/pursuit.png" width="84" alt=""><br><b>Rượt xe</b></td>
  </tr>
</table>

**Thời xưa**

<table>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/market.png" width="84" alt=""><br><b>Chợ phiên</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/tavern.png" width="84" alt=""><br><b>Quán rượu</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/farm.png" width="84" alt=""><br><b>Động vật nông trại</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/country.png" width="84" alt=""><br><b>Đường làng</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/cavalry.png" width="84" alt=""><br><b>Kỵ binh</b></td>
  </tr>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/monsters.png" width="84" alt=""><br><b>Quái vật</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/boss.png" width="84" alt=""><br><b>Trùm khổng lồ</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/magic.png" width="84" alt=""><br><b>Đấu phép</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/tavern_brawl.png" width="84" alt=""><br><b>Đánh lộn quán rượu</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/aftermath.png" width="84" alt=""><br><b>Tàn cuộc</b></td>
  </tr>
</table>

<table>
  <tr>
    <td width="50%"><img src="docs/media/cavalry.webp" alt="Kỵ binh"></td>
    <td width="50%"><img src="docs/media/boss.webp" alt="Trùm khổng lồ"></td>
  </tr>
  <tr>
    <td align="center"><b>Kỵ binh</b><br>Xông thẳng qua đội hình, vòng lại rồi xông tiếp. Ai té thì con ngựa chạy luôn một mình</td>
    <td align="center"><b>Trùm khổng lồ</b><br>Gầm một tiếng rồi đập một phát là cả đám văng. Ai chưa chết thì lồm cồm bò dậy</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/magic.webp" alt="Phép thuật"></td>
    <td width="50%"><img src="docs/media/market.webp" alt="Chợ phiên"></td>
  </tr>
  <tr>
    <td align="center"><b>Phép thuật</b><br>Cầu lửa, sét, đóng băng, khiên phép, và cứu người ngã đứng dậy</td>
    <td align="center"><b>Chợ phiên</b><br>Người ta ghé ngó hàng, trả tiền, xách giỏ đi</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/tavern.webp" alt="Quán rượu"></td>
    <td width="50%"><img src="docs/media/aftermath.webp" alt="Tàn cuộc"></td>
  </tr>
  <tr>
    <td align="center"><b>Quán rượu</b><br>Uống, nói chuyện, nghe đàn. Một keyframe là cả quán nâng ly</td>
    <td align="center"><b>Tàn cuộc</b><br>Vũ khí cắm đất, cờ rách, lửa khói. Keyframe cho hiện dần cũng được</td>
  </tr>
</table>

<table>
  <tr>
    <td width="50%"><img src="docs/media/raid.webp" alt="Công an tới"></td>
    <td width="50%"><img src="docs/media/brawl.webp" alt="Ẩu đả"></td>
  </tr>
  <tr>
    <td align="center"><b>Công an tới</b><br>Xe hú còi đậu mỗi chiếc một kiểu. Người giơ tay, người bỏ chạy, người bị còng dẫn ra xe</td>
    <td align="center"><b>Ẩu đả</b><br>Cãi nhau, xô đẩy, túm cổ áo, quăng ra rồi chạy vào lại. Tự tản thành từng cặp</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/fear.webp" alt="Vùng sợ"></td>
    <td width="50%"><img src="docs/media/doors.webp" alt="Cửa ra vào"></td>
  </tr>
  <tr>
    <td align="center"><b>Vùng sợ</b><br>Gắn vào một replay: nhân vật đi tới đâu, người ta giơ tay tới đó</td>
    <td align="center"><b>Cửa ra vào</b><br>NPC tự mở cửa bước ra, hành lang từ vắng thành đông</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/fans.webp" alt="Bu theo nhân vật chính"></td>
    <td width="50%"><img src="docs/media/pursuit.webp" alt="Rượt đuổi"></td>
  </tr>
  <tr>
    <td align="center"><b>Bu theo nhân vật chính</b><br>Chọn một replay: người ta né đường, ngoái nhìn, chạy tới vây quanh, giơ điện thoại lên quay</td>
    <td align="center"><b>Rượt đuổi</b><br>Cảnh sát đuổi theo một replay hoặc một người chạy trốn. Xe khác tấp vào lề, dân dạt ra</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/crossroads.webp" alt="Ngã tư có đèn"></td>
    <td width="50%"><img src="docs/media/accident.webp" alt="Tai nạn"></td>
  </tr>
  <tr>
    <td align="center"><b>Ngã tư có đèn</b><br>Đèn đổi màu, xe dừng trước vạch, người chờ tới lượt mới qua</td>
    <td align="center"><b>Tai nạn</b><br>Một xe mất lái, xe sau tông vào, rồi cả phố đứng lại nhìn</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/rain.webp" alt="Trời mưa"></td>
    <td width="50%"><img src="docs/media/evening.webp" alt="Ban đêm"></td>
  </tr>
  <tr>
    <td align="center"><b>Trời mưa</b><br>Người có dù thì bung dù, người không có thì chạy đi trú</td>
    <td align="center"><b>Ban đêm</b><br>Đèn pha rọi đường, cửa sổ sáng đèn, ngoài phố vắng hơn</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/battle.webp" alt="Chiến trường"></td>
    <td width="50%"><img src="docs/media/shootout.webp" alt="Đấu súng"></td>
  </tr>
  <tr>
    <td align="center"><b>Chiến trường</b><br>Hai phe lao vào nhau. Hạ được một người thì tìm người tiếp theo, cung thủ bắn từ phía sau</td>
    <td align="center"><b>Đấu súng</b><br>Họ chạy tới chỗ núp, ló ra bắn, rồi núp lại. Tường trong map cũng dùng để núp</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/traffic.webp" alt="Xe cộ"></td>
    <td width="50%"><img src="docs/media/stop.webp" alt="Trạm xe buýt"></td>
  </tr>
  <tr>
    <td align="center"><b>Xe cộ</b><br>Xe giữ khoảng cách, nhường người qua đường, và người né xe</td>
    <td align="center"><b>Trạm xe buýt</b><br>Khách đứng chờ, xe ghé lại, người xuống trước rồi người lên</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/vanish.webp" alt="Tan biến"></td>
    <td width="50%"><img src="docs/media/rush.webp" alt="Giờ cao điểm"></td>
  </tr>
  <tr>
    <td align="center"><b>Tan biến</b><br>Đi tới cuối đường thì tan dần từng điểm ảnh, rồi người khác xuất hiện</td>
    <td align="center"><b>Giờ cao điểm</b><br>Có người trễ giờ phải chạy. Ai bị va sẽ đứng lại nhìn theo</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/audience.webp" alt="Khán giả"></td>
    <td width="50%"><img src="docs/media/hall.webp" alt="Hành lang"></td>
  </tr>
  <tr>
    <td align="center"><b>Khán giả</b><br>Nhìn theo điểm bạn di chuyển, lâu lâu quay sang bàn tán, vỗ tay, nhún vai</td>
    <td align="center"><b>Hành lang</b><br>Từng nhóm đứng nói chuyện dọc tường bệnh viện, văn phòng, người khác đi ngang</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/queue.webp" alt="Xếp hàng"></td>
    <td width="50%"><img src="docs/media/parade.webp" alt="Diễu hành"></td>
  </tr>
  <tr>
    <td align="center"><b>Xếp hàng</b><br>Người đầu xong việc thì cả hàng nhích lên</td>
    <td align="center"><b>Diễu hành</b><br>Từng hàng đi đều bước, qua khúc cua vẫn đều</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/gather.webp" alt="Tụ tập"></td>
    <td width="50%"><img src="docs/media/panic.webp" alt="Hoảng loạn"></td>
  </tr>
  <tr>
    <td align="center"><b>Tụ tập</b><br>Một keyframe là cả đám kéo tới, đứng thành vòng đều quanh sân khấu</td>
    <td align="center"><b>Hoảng loạn</b><br>Bật nguy hiểm đúng lúc là ai cũng bỏ chạy</td>
  </tr>
</table>

- **Mỗi người một vẻ.** NPC mặc skin ngẫu nhiên trong một thư mục: skin mod tự vẽ, file của bạn, hoặc skin mod tải về. Mod tự nhận ra skin nào wide, skin nào slim
- **Mỗi người một dáng.** 165 animation có khuỷu tay và đầu gối: mỗi người đi, đứng, nói chuyện, phản ứng, đánh nhau một kiểu, và quay đầu về phía người đang nói với mình
- **Model của bạn** cũng dùng được. NPC mặc được mọi form của BBS, và bạn chọn animation cho nó
- **Đường cong** đi qua các điểm, di chuyển điểm bằng gizmo hoặc keyframe. Nhiều đường cắt nhau thì NPC rẽ từ đường này sang đường kia
- **Các vùng** để NPC ở trong, không được vào (ô vuông hoặc vòng tròn, cỡ nào cũng được), tụ tập, nhìn vào, bỏ chạy, hoặc sợ hãi giơ tay. Vùng nào cũng đi theo một replay được
- **Biết nhân vật chính là ai.** Chọn một replay: đám đông né đường, ngoái nhìn, bu theo hoặc bỏ chạy, xe thắng lại, và cả một phe đánh nhau có thể nhắm vào nhân vật đó
- **Trên tay có đồ.** Điện thoại, cà phê, túi xách, cặp, giỏ, đuốc. Trời mưa thì bung dù
- **Các đám đông để ý tới nhau.** Người ở replay này né hoặc dừng lại nói chuyện với người ở replay khác. Mặc định là tắt
- **Tách một NPC** thành replay riêng bằng một cú bấm, có sẵn keyframe để chỉnh tiếp
- **Câu thoại** trên đầu, tự viết được, bật tắt bằng một nút
- **Biết mặt đất:** đứng trên block, bước lên bậc, tự tìm đường vòng qua nhà và tường
- **Lần nào cũng y hệt** khi tua hay xuất video. Đổi seed là ra đám đông khác

Các đoạn phim trên trang này được xuất bằng chính BBS. Thị trấn chỉ dùng để demo.

## Tải về

Cần Minecraft **1.20.1**, Fabric, Fabric API và **BBS FS 2.7**. Không dùng được với BBS CML hay bản BBS gốc.

1. Mở [bản phát hành mới nhất](https://github.com/krohski2007/BBS-Crowd/releases/latest)
2. Tải file `bbs-crowd-….jar` ở mục **Assets**
3. Bỏ file đó vào thư mục `mods`

## Bắt đầu nhanh

1. **Thêm một replay** vào film, bấm *Chọn* rồi lấy một mẫu ở mục *Đám đông*, *Thời xưa*, *Xe cộ*, *Đánh nhau* hoặc *Rượt đuổi*
2. Bấm *Chỉnh sửa* và mở tab **Đường đi và vùng**. Thêm điểm và vùng, rồi bấm vào chúng trong khung xem trước để di chuyển
3. Muốn đổi người thì mở tab **Model**: bỏ skin vào thư mục, tải skin về, hoặc bấm `+` để dùng model của bạn

<p align="center">
  <img src="docs/media/places-vi.webp" width="800" alt="Tab Đường đi và vùng">
</p>

**Muốn có vụ nổ:** bấm *Thêm nguy hiểm*, tắt mục *Bật* của nó, rồi keyframe `enabled` bật lên đúng lúc nổ.

[Hướng dẫn đầy đủ](docs/GUIDE.vi.md) giải thích từng mục cài đặt, có hình.

## Cần biết

- Cả đám được vẽ gộp nên nhẹ hơn nhiều so với từng ấy replay, nhưng mỗi NPC vẫn là một model đầy đủ. Bị lag thì giảm *Số NPC* hoặc *Khoảng cách hiển thị*
- NPC chỉ bám mặt đất khi ở trong film. Bảng chỉnh form luôn hiện sàn phẳng
- NPC tự tìm đường vòng trong khoảng 25 block. Xa hơn thì hãy vẽ đường
- *Theo trời* lấy giờ và thời tiết của thế giới ngay lúc đó cho cả film. Muốn trời tối hay đổ mưa giữa film thì dùng curve của film, hoặc keyframe *Mưa* và *Ban đêm*
- *Tải skin ngẫu nhiên* lấy các skin công khai mới nhất trên [MineSkin](https://mineskin.org). Ai cũng đăng lên đó được, nên hãy xem qua thư mục trước khi quay
- Mod chạy được chung với Sodium và Iris. Đã thử với Complementary Reimagined, các shader pack khác thì chưa

## Tác giả

Làm bởi [krohski](https://github.com/krohski2007), code do Claude viết. Dựa trên [BBS FS](https://github.com/Wemppy4/bbs-fs) của Wemppy4 và mod BBS của McHorse.

Phát hành theo [giấy phép MIT](LICENSE). Cách tự build nằm trong [README tiếng Anh](README.md#for-developers).
