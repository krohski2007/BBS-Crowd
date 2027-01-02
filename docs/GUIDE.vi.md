<p align="center"><img src="banner.jpg" alt="BBS Crowd"></p>

# Hướng dẫn

[English](GUIDE.md) · **Tiếng Việt** · [Về trang chính](../README.vi.md)

1. [Thêm đám đông](#1-thêm-đám-đông)
2. [Chọn model và animation](#2-chọn-model-và-animation)
3. [Chỉ chỗ cho NPC đi](#3-chỉ-chỗ-cho-npc-đi)
4. [Chỉnh cách sinh hoạt](#4-chỉnh-cách-sinh-hoạt)
5. [Tạo sự kiện bằng keyframe](#5-tạo-sự-kiện-bằng-keyframe)
6. [Xe cộ](#6-xe-cộ)
7. [Đánh nhau](#7-đánh-nhau)
8. [Rượt đuổi](#8-rượt-đuổi)
9. [Nhân vật chính, mưa và ban đêm](#9-nhân-vật-chính-mưa-và-ban-đêm)
10. [Tách một NPC ra riêng](#10-tách-một-npc-ra-riêng)
11. [Thời xưa](#11-thời-xưa)
12. [Khi có gì đó không ổn](#khi-có-gì-đó-không-ổn)

## 1. Thêm đám đông

<img src="media/film-vi.webp" alt="Đám đông trong film editor">

Thêm một replay vào film, bấm *Chọn*, rồi tìm mục **Đám đông**. Có mười một mẫu để bắt đầu:

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/street.png" width="56" alt=""> | **Phố đi bộ** | NPC đi theo đường, dừng lại tám chuyện, tới cuối đường thì tan biến |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/rush.png" width="56" alt=""> | **Giờ cao điểm** | Có người trễ giờ phải chạy và va vào người khác |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/square.png" width="56" alt=""> | **Quảng trường** | NPC đi loanh quanh trong một vùng, tám chuyện, chán thì đi về |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/audience.png" width="56" alt=""> | **Khán giả** | NPC đứng tại chỗ, nhìn vào điểm chú ý và bàn tán về nó |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/hall.png" width="56" alt=""> | **Hành lang** | Từng nhóm nói chuyện dọc tường của một hành lang cong, người khác đi ngang |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/queue.png" width="56" alt=""> | **Xếp hàng** | NPC xếp hàng. Người đầu xong việc thì rời đi |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/parade.png" width="56" alt=""> | **Diễu hành** | Từng hàng NPC đi đều bước theo đường |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/escape.png" width="56" alt=""> | **Tháo chạy** | Một con phố sắp có chuyện: đã đặt sẵn một vùng nguy hiểm |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/village.png" width="56" alt=""> | **Dân làng** | Dân làng đủ nghề và vài đứa nhỏ, chọn là dùng được liền |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/evening.png" width="56" alt=""> | **Phố đêm** | Một con phố biết trời tối, trời mưa, và có người cầm đồ trên tay |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/fans.png" width="56" alt=""> | **Người hâm mộ** | Đám đông bu theo một replay |

Các mẫu chỉ khác nhau ở cài đặt, nên sau này đổi qua lại được. Đám đông di chuyển theo replay như mọi form khác.

Bấm *Chỉnh sửa* để mở đám đông. Ba tab đầu tiên bên phải là của addon.

## 2. Chọn model và animation

<img align="right" src="media/models-vi.webp" width="300" alt="Tab Model">

**Model** là tab thứ hai. Khi chưa thêm model thì mỗi người mặc một skin ngẫu nhiên.

**Thư mục skin** là `config/bbs/assets/crowd_skins`, bên trong có `wide` và `slim`. Bấm *Mở thư mục* là tới.

- Bỏ skin của bạn vào thư mục nào cũng được. Mod tự nhận ra skin nào wide, skin nào slim
- *Tải skin ngẫu nhiên* lấy 24 skin công khai mới nhất trên [MineSkin](https://mineskin.org). Ai cũng đăng lên đó được, nên hãy xem qua trước khi quay
- *Lấy skin theo tên* hỏi tên người chơi rồi lấy skin họ đang mặc
- *Vẽ thêm 20 người* tạo người mới, không cần mạng
- Skin nào không thích thì xóa file

**Model của bạn:** `+` để thêm, `-` để xóa cái đang chọn, *Chọn* để lấy bất kỳ form nào có trong BBS.

- *Skin* cho mỗi người dùng model này một skin khác nhau trong thư mục: tất cả, chỉ wide, hoặc chỉ slim. Dành cho model dùng skin người chơi
- *Tần suất* là model đó xuất hiện nhiều cỡ nào so với các model khác. Đặt 3 và 1 thì cái đầu đông gấp ba
- *Cỡ* để phóng to hoặc thu nhỏ model

Mỗi model có animation riêng cho từng việc NPC làm:

| Hành động | Là lúc | Tự nhận nếu animation tên là |
|---|---|---|
| `idle` | đứng yên | idle, stand, standing |
| `walk` | đi | walk, walking, running |
| `run` | chạy | run, sprint, sprinting |
| `talk` | nói chuyện | talk, talking, chat, speak |
| `walk_talk` | vừa đi vừa nói | walk_talk, walk_talking, talk_walk |
| `panic` | hoảng loạn | panic, scared, flee |
| `watch` | đứng xem | watch, watching |
| `react` | cảm thán | react, cheer, clap, wave, laugh |

`animation.farmer.walk` cũng được tính là `walk`. Tên khác thì bấm vào hành động rồi chọn animation trong danh sách. Model thiếu animation nào thì addon lấy cái gần nhất: hoảng loạn dùng `run`, chạy dùng `walk` nhanh hơn, nói chuyện và đứng xem dùng `idle`.

**Nhiều kiểu cho một việc:** model có `talk`, `talk_2`, `talk_3`… thì mỗi NPC lấy một kiểu. Hành động nào cũng làm vậy được.

*Tốc độ* và *Mờ* (chuyển mượt giữa hai animation) ở dưới là của hành động đang chọn. **Dùng cho mọi model** chép tất cả sang các model còn lại, rất tiện khi chúng có animation giống nhau.

<br clear="right">

## 3. Chỉ chỗ cho NPC đi

<img src="media/places-vi.webp" alt="Tab Đường đi và vùng">

**Đường đi và vùng** là tab thứ ba. Mọi thứ bạn thêm ở đây đều là body part của đám đông nên sẽ hiện trong danh sách bên trái. Bấm vào nó trong khung xem trước hoặc trong danh sách, rồi kéo bằng gizmo.

**Đường đi** đi qua các điểm theo thứ tự trong danh sách.

| Cài đặt | |
|---|---|
| *Thêm điểm* | Thêm điểm vào đường đang chọn |
| *Thêm đường khác* | Bắt đầu một đường mới. NPC được chia ra khắp các đường |
| *Độ rộng* | Đường rộng bao nhiêu block |
| *Tới cuối* | NPC biến mất dần, quay lại, đi lại từ đầu, hoặc đi vòng tròn |
| *Hướng đi* | Hai chiều, ai cũng đi bên phải, hoặc chỉ một chiều |
| *Rẽ sang đường khác* | Ở chỗ hai đường cắt nhau, NPC hay rẽ sang đường kia cỡ nào |
| *Đường cong* | Đường cong mượt thay vì đường thẳng |

*Đi lại từ đầu* làm NPC nhảy về điểm đầu, nên hãy để hai đầu đường ngoài khung hình. Còn *Biến mất dần* thì quay thẳng vào được.

Chọn riêng một điểm và chỉnh **Dừng ở đây** thì lâu lâu có người dừng lại nhìn sang bên, ví dụ như ngó tiệm.

**Vùng** có các loại:

| | Vùng | NPC làm gì |
|---|---|---|
| 👁 | **Điểm chú ý** (Attention) | Nhìn về phía nó mà không kéo lại gần. Di chuyển bằng keyframe thì ánh mắt nhìn theo |
| 🟨 | **Vùng tụ tập** (Gather) | Kéo tới, đứng thành vòng đều và nhìn vào giữa khi bật *Tụ tập* |
| 🟧 | **Vòng tròn cấm, ô vuông cấm** (Avoid) | Đi vòng qua |
| 🟩 | **Phạm vi** (Bounds) | Chỉ ở trong này |
| 🟥 | **Nguy hiểm** (Danger) | Bỏ chạy khỏi đây khi nó đang bật |
| 🟪 | **Vùng sợ** (Fear) | Giơ tay, quỳ xuống, lùi lại hoặc bỏ chạy. Ra khỏi vùng một lúc thì hết sợ |

Chọn một vùng để đổi kích thước, hoặc đổi nó thành hình tròn rồi chỉnh *Đường kính*. Riêng điểm chú ý và nguy hiểm có *Tầm ảnh hưởng*, tức là đứng cách bao xa thì vẫn để ý.

**Vùng nào cũng đi theo một replay được:** chọn vùng, bấm *Đi theo* rồi chọn replay. Ví dụ tên cướp đi tới đâu thì người quanh đó giơ tay tới đó. Nút *Đầu hàng* 🔑 ngay dưới chọn *ngẫu nhiên* (mỗi người một kiểu) hay *cả đám* cùng giơ tay.

### Cửa ra vào

<img src="media/doors.webp" alt="Cửa hành lang mở ra, người ta kéo tới">

NPC tự mở cửa bước ra, rồi đi về cũng bằng cửa, và chỉ hiện ra hay biến mất ở sau cánh cửa.

- *Tự tìm cửa dọc đường*: mod tự tìm các cửa ở hai bên đường đi. Mẫu *Hành lang* đã bật sẵn
- *Thêm cửa*: đặt một điểm cửa trước cửa bất kỳ, hoặc trước chỗ không có cửa như miệng hẻm. Tắt *Tự mở cửa* nếu muốn cửa đứng yên

Cửa gỗ, cửa sắt, cửa đôi và cổng rào đều được. Cửa mở chỉ là hình ảnh, thế giới của bạn không bị đổi block nào. Không có cửa thì họ đi vào từ hai đầu đường.

Muốn hành lang từ vắng thành đông thì đặt keyframe cho *Độ đông* 🔑 ở mục *Đến và đi*: 0 là vắng tanh, 1 là đủ người. Họ kéo tới và bỏ về từng nhóm, không ai hiện ra cùng lúc.

## 4. Chỉnh cách sinh hoạt

<img align="right" src="media/crowd-vi.webp" width="300" alt="Tab Đám đông">

**Đám đông** là tab đầu tiên.

| Cài đặt | |
|---|---|
| *Số NPC* 🔑 | Có bao nhiêu NPC, nhiều nhất là 300 |
| *Đi theo đường* | Bấm để đổi: đi loanh quanh, đứng tại chỗ, xếp hàng, diễu hành, hoặc nói chuyện ở hành lang |
| *Seed* | Đổi số là ra đám đông khác. Nút bên cạnh chọn số giùm bạn |
| *Đám đông khác* | Kệ các đám đông ở replay khác, né nhau, hoặc nói chuyện với nhau luôn. Đám kia cũng phải bật |
| *Chạy* 🔑 | Chạy thay vì đi, và không dừng lại nói chuyện |
| *Tụ tập* 🔑 | Kéo tới vùng tụ tập gần nhất |
| *Hoảng loạn* 🔑 | Tất cả hoảng loạn chạy tán loạn |

🔑 là keyframe được.

<br clear="right">

Bên dưới là các mục. Bạn chỉ thấy những mục có tác dụng với kiểu đám đông đang chọn.

| Mục | |
|---|---|
| **Câu thoại** | *Hiện câu thoại* bật tắt chữ trên đầu NPC. Tự viết câu ở ô *Lời thoại*, cách nhau bằng dấu `\|` |
| **Vội vã và đi chung** | Bao nhiêu người trễ giờ phải chạy 🔑, họ né hay va vào người khác, và bao nhiêu người đi theo cặp vừa đi vừa nói |
| **Nói chuyện** | Tắt thì không ai dừng lại nói chuyện. Hoặc chỉnh hay nói cỡ nào 🔑, nói bao lâu, mấy người một nhóm, và hay dừng lại nhìn quanh cỡ nào 🔑 |
| **Hành lang** | Các nhóm đứng ở tường nào, bao nhiêu người đi ngang, bao nhiêu người đứng một mình |
| **Xếp hàng** | Mấy giây thì xong một người. Để 0 thì hàng đứng yên |
| **Diễu hành** | Mấy người một hàng ngang, và các hàng cách nhau bao xa |
| **Tốc độ** | Đi bộ 🔑 và chạy 🔑 tính bằng block mỗi giây, nhanh chậm khác nhau bao nhiêu, và tốc độ của mọi animation 🔑 |
| **Bàn tán** | Người đang xem hoặc đang chờ hay quay sang nói nhỏ, vỗ tay, chỉ trỏ, nhún vai cỡ nào 🔑 |
| **Đến và đi** | *Độ đông* 🔑 từ 0 tới 1, lâu lâu có người đi về và người mới tới 🔑, họ biến mất kiểu gì và trong bao lâu |
| **Khác** | Khoảng cách giữa các NPC, độ lệch chiều cao, khoảng cách hiển thị, bóng và *Bám mặt đất* |

**Biến mất** mặc định là *tan từng điểm ảnh*. *Trong suốt dần* thì mượt hơn nhưng có thể hiện sai khi dùng shader.

Người skin ngẫu nhiên tự bước khớp với tốc độ đi. Nếu model của bạn bị trượt chân thì chỉnh *Animation*.

## 5. Tạo sự kiện bằng keyframe

<img src="media/keyframes-vi.webp" alt="Keyframe bật nguy hiểm">

**Của cả đám đông:** chọn replay rồi mở mục có biểu tượng hình người cạnh timeline. Các track *Hoảng loạn*, *Tụ tập*, *Chạy*… nằm ở đó.

**Của điểm và vùng:** chọn chúng trong *Body parts* hoặc bấm vào chúng trong khung xem trước. Track của chúng nằm trong mục có biểu tượng khối vuông, và cũng di chuyển được bằng keyframe.

Làm một vụ nổ như trong hình:

1. Lấy mẫu *Tháo chạy*, hoặc thêm **Nguy hiểm** vào chỗ nổ, rồi chỉnh *Tầm ảnh hưởng*
2. Chọn nó trong *Body parts* (tên là *Danger*) và mở mục có khối vuông
3. Ở track `enabled`, đặt một keyframe tắt ở tick 0 và một keyframe bật ở tick nổ
4. Sau đó tắt lại nếu muốn mọi người bình tĩnh và đi tiếp

Addon không tạo ra vụ nổ. Bạn tự thêm bằng particle, block hoặc thứ gì bạn quen dùng.

> [!TIP]
> Khi có hai nhóm làm hai việc khác nhau, ví dụ con phố cạnh quảng trường, hãy dùng hai replay riêng. Bật *Đám đông khác* ở cả hai để họ không đi xuyên qua nhau.

## 6. Xe cộ

<img src="media/traffic.webp" alt="Xe chạy trong phố, người đi hai bên">

Xe cộ là một form riêng, nằm ở mục **Xe cộ** ngay dưới *Đám đông*:

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/road.png" width="56" alt=""> | **Đường phố** | Hai chiều, đủ loại xe |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/jam.png" width="56" alt=""> | **Kẹt xe** | Xe nối đuôi nhau nhích từng chút |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/bikes.png" width="56" alt=""> | **Đường xe máy** | Gần như toàn xe máy có người lái |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/highway.png" width="56" alt=""> | **Cao tốc** | Bốn làn, chạy nhanh |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/crossroads.png" width="56" alt=""> | **Ngã tư** | Hai con đường, có đèn và vạch qua đường |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/bus_stop.png" width="56" alt=""> | **Trạm xe buýt** | Khách chờ, xe ghé lại, người lên kẻ xuống |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/accident.png" width="56" alt=""> | **Tai nạn** | Xe tới kế tiếp mất lái, xe sau tông vào |

Lấy một mẫu rồi kéo các điểm của con đường. Vậy là xong: xe tự giữ khoảng cách, giảm tốc khi vào cua, sáng đèn thắng, và tan biến ở cuối đường.

<img align="right" src="media/traffic-vi.webp" width="300" alt="Bảng Xe cộ">

| Cài đặt | |
|---|---|
| *Số xe* 🔑, *Tốc độ* 🔑 | Đường đầy thì xe dư đợi có chỗ mới ra |
| *Dừng xe* 🔑 | Tất cả thắng lại và chờ, giống như gặp đèn đỏ |
| *Để ý người khác* | Xe nhường người của đám đông, còn người thì né xe và chờ ở lề. Bên đám đông phải bật *Đám đông khác* |
| *Con đường* | Một hay hai chiều, chạy bên phải hay bên trái, số làn, và chạy vòng tròn thay vì tan biến |
| *Thêm con đường* | Đường thứ hai cắt ngang đường đầu. Ở ngã tư, ai tới trước đi trước |
| *Đèn giao thông* | Mọi chỗ hai đường cắt nhau đều có đèn và vạch. *Đèn xanh* là bao nhiêu giây |
| *Dừng xe cho* | Chọn một replay: nhân vật đó bước xuống đường là xe thắng lại |
| *Loại xe* | Mỗi loại gặp nhiều hay ít. 0 là không có |

**Xe của bạn:** ở tab *Xe của bạn*, thêm model BBS nào cũng được và ghi chiều dài, chiều rộng của nó. Khớp nào tên có chữ `wheel` sẽ tự quay, có thêm chữ `front` thì bẻ lái.

<br clear="right">

### Vạch qua đường, trạm đón khách, tai nạn

Ba nút ở mục *Đèn, trạm và tai nạn* thêm một cột mốc lên đường. Kéo nó tới chỗ bạn muốn:

| | |
|---|---|
| **Vạch qua đường** | Có đèn thì xe và người đi theo đèn. Không đèn thì hai bên nhường nhau |
| **Trạm đón khách** | Đặt cạnh đường, bên phía xe cần ghé. Xe buýt và taxi luôn ghé, xe con thì tùy bạn bật |
| **Tai nạn** 🔑 | Đặt lên làn muốn xảy ra, rồi keyframe `enabled`: vừa bật là xe tới kế tiếp mất lái, tắt đi thì xe hỏng biến mất. Người của đám đông giật mình lùi lại rồi đứng nhìn |

Muốn người đi bộ chờ đèn và đứng xem tai nạn thì bật *Để ý người khác* ở xe cộ, và *Đám đông khác* ở đám đông.

## 7. Đánh nhau

<img src="media/battle.webp" alt="Hai đạo quân lao vào nhau">

Mục **Đánh nhau** có bốn mẫu:

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/battle.png" width="56" alt=""> | **Chiến trường** | Hai đạo quân có kiếm, khiên, rìu, búa, giáo, và cung thủ đứng sau. Ai hạ được đối thủ thì tìm người tiếp theo |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/brawl.png" width="56" alt=""> | **Ẩu đả** | Cãi nhau, xô đẩy rồi đấm đá, túm cổ áo, quăng ra, ngã rồi lại đứng dậy |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/duel.png" width="56" alt=""> | **Đấu tay đôi** | Một chọi một |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/shootout.png" width="56" alt=""> | **Đấu súng** | Hai bên chạy tới chỗ núp, ló ra bắn, rồi núp lại |

Mỗi phe có một lá cờ. Kéo hai lá cờ tới chỗ xuất phát là trận đánh chạy được.

<img align="right" src="media/fight-vi.webp" width="300" alt="Bảng Đánh nhau">

| Cài đặt | |
|---|---|
| *Kết quả* | Phe nào thắng, ai hơn thì thắng, hoặc đánh mãi không hết |
| *Bắt đầu đánh* 🔑 | Chưa bật thì hai bên đứng thành hàng chờ |
| *Rút lui* 🔑 | Phe đó quay lưng bỏ chạy |
| *Số người* 🔑 | Riêng cho từng phe, nhiều nhất là 150 |
| *Vũ khí*, *Trang phục*, *Màu* | Cũng riêng cho từng phe |
| *Độ ác liệt* 🔑 | Người ngã nhanh hay chậm |
| *Người ngã nằm lại* | Bao nhiêu giây rồi tan biến. 0 là nằm luôn |
| *Đã đánh được* | Vào film là trận đánh đang diễn ra giữa chừng |
| *Số thùng núp* | Cho đấu súng. Tường và block có sẵn trong map thì tự được dùng để núp |
| *Để ý người khác* | Người của các đám đông đứng xem ẩu đả, còn thấy vũ khí thì bỏ chạy |

**Cả đám đánh một người:** ở mục *Nhân vật chính*, chọn một replay rồi chọn phe nhắm vào. Mỗi lúc ba người xông vào, số còn lại vây quanh. Nhân vật đỡ hay té là do keyframe của bạn. Cho phe kia 0 người là thành cả đám đánh một.

**Tản ra** (chỉ có ở ẩu đả): bật thì họ chia thành từng cặp, có chỗ hai người đánh một, có người bị quăng ra rồi chạy vào lại. Tắt thì cả đám dồn một chỗ. Các đòn tự trộn với nhau nên không phải chỉnh gì.

<img src="media/raid.webp" alt="Công an tới dẹp ẩu đả">

<img align="right" src="media/police-vi.webp" width="300" alt="Mục Công an, Sợ và đầu hàng">

**Công an tới:** kéo *Khả năng công an tới* 🔑 lên. 0 là không bao giờ, 1 là chắc chắn, ở giữa thì tùy *Seed*. Đặt keyframe kéo lên 1 là họ tới đúng lúc đó. Có người giơ tay, có người bỏ chạy, có người chống lại. Bị còng rồi thì vài người bị dẫn ra xe.

- *Thêm đường xe công an*: xe chạy theo các điểm này rồi đậu quanh chỗ đánh nhau. Không vẽ thì xe tự tìm một hướng thoáng
- Không có đường cho xe, như ở trong nhà, thì họ chạy bộ tới. *Thêm cửa* để họ vào bằng cửa đó

**Vùng sợ** cũng dùng được trong mọi trận đánh: ai ở trong thì buông tay đầu hàng hoặc bỏ chạy.

Đổi *Seed* là ra trận khác. Muốn dùng model của bạn thì thêm ở tab *Model* rồi chọn cho phe nào. Addon tìm animation tên `attack`, `block`, `dodge`, `hurt`, `death`, `ready`, `aim`, `fire`; thiếu animation ngã thì cả người đổ xuống.

<br clear="right">

## 8. Rượt đuổi

<img src="media/pursuit.webp" alt="Xe cảnh sát rượt theo trong đêm">

Mục **Rượt đuổi** có hai mẫu: *Rượt bộ* và *Rượt xe*. Có hai cách dùng:

- **Đuổi theo một replay của bạn.** Ở *Ai bỏ chạy*, chọn replay đó. Cảnh sát đi đúng con đường nhân vật đã đi, qua cả cửa và hẻm, nên không bao giờ bị kẹt
- **Để mod tự cho người chạy.** Bỏ trống *Ai bỏ chạy* rồi kéo các điểm của đường chạy

| Cài đặt | |
|---|---|
| *Bắt đầu chạy* 🔑 | Chưa bật thì tất cả đứng chờ |
| *Bị bắt* 🔑 | Cảnh sát vây lại, chĩa súng, người trong xe cũng bước ra |
| *Tốc độ* 🔑, *Cách bao xa* 🔑 | Chạy nhanh hay chậm, và người đuổi bám sát tới đâu |
| *Cảnh sát chạy bộ*, *Xe cảnh sát* | Có bao nhiêu người, bao nhiêu xe hú còi |
| *Đậu lộn xộn* | Lúc bắt được thì xe đậu ra sao. 0 là thẳng hàng, 1 là mỗi xe một kiểu. Ngoài trống thì tỏa quanh, trong phố thì đậu chéo, trong hẻm thì nối đuôi nhau |
| *Hết đường* | Chạy thoát rồi chạy lại từ đầu, hoặc bị bắt ở điểm cuối |
| *Để ý người khác* | Người đi đường dạt ra và nhìn theo, xe khác tấp vào lề. Bên kia cũng phải bật |

<img src="media/roundup.webp" alt="Xe cảnh sát đậu mỗi chiếc một kiểu">

## 9. Nhân vật chính, mưa và ban đêm

<img src="media/fans.webp" alt="Đám đông vây quanh một nhân vật">

**Nhân vật chính.** Trong bảng *Đám đông*, mở mục *Nhân vật chính* và chọn một replay, hoặc *Mọi nhân vật trong film*. Người ta né đường và ngoái đầu nhìn. *Bu theo* 🔑 và *Bỏ chạy* 🔑 đặt keyframe được, nên cả phố có thể đang đi bình thường rồi ùa tới đúng lúc bạn muốn.

**Đồ cầm tay.** Mục *Đồ cầm tay* chọn bao nhiêu người cầm đồ, và là đồ hiện đại hay thời xưa. Có chuyện đáng xem thì người cầm điện thoại giơ lên quay.

**Mưa và ban đêm.** Các mẫu mới tự nhìn trời:

- *Mưa*: người có dù thì bung dù, người không có thì chạy, hoặc vào chỗ có mái đứng trú. Xe chạy chậm lại và bật đèn
- *Ban đêm*: ngoài đường vắng hơn, xe có đèn rọi, và *Cửa sổ sáng đèn* làm kính nhà cửa xung quanh sáng lên mà không đổi block nào

*Theo trời* lấy giờ và thời tiết của thế giới ngay lúc đó cho cả film. Nếu film có curve chỉnh mặt trời hay thời tiết thì mod theo đúng curve ở từng tick. Còn không thì đặt keyframe cho *Mưa* 🔑 và *Ban đêm* 🔑.

Film làm bằng bản cũ không đổi gì: các mục này đều tắt cho tới khi bạn bật. Riêng đám đông và ẩu đả làm từ trước bản 0.5 có thêm nút *Dùng kiểu mới*.

## 10. Tách một NPC ra riêng

Khi muốn tự tay chỉnh một người trong đám đông hoặc trong trận đánh:

1. Chọn replay đó, bấm **Tách NPC** ở bảng thông tin replay
2. Bấm vào người bạn muốn. Người đang trỏ chuột vào có khung xanh bao quanh

Người đó thành một replay riêng, có sẵn keyframe đường đi, hướng nhìn và animation, còn trong nhóm thì không vẽ nữa. Người khác vẫn né chỗ đó như cũ. Muốn trả về thì bấm *Trả NPC đã tách về* ở mục *Khác*.

## 11. Thời xưa

Mọi thứ của cái thời chưa có điện thoại nằm trong một mục riêng, **Thời xưa**. Chúng cũng là đám đông, đường xe và trận đánh như mấy mẫu khác, nên cái gì bạn biết rồi thì ở đây cũng xài được.

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/market.png" width="56" alt=""> | **Chợ phiên** | Sáu sạp hàng có người bán, đám đông tự ghé mua |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/tavern.png" width="56" alt=""> | **Quán rượu** | Bàn nhậu, quầy rượu, thùng rượu đứng uống và một nhạc công |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/farm.png" width="56" alt=""> | **Động vật nông trại** | Gà, cừu, bò, heo, dê, mèo, chó đi loanh quanh |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/country.png" width="56" alt=""> | **Đường làng** | Người cưỡi ngựa, xe chở hàng, xe ngựa quý tộc thay cho xe hơi |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/cavalry.png" width="56" alt=""> | **Kỵ binh** | Hiệp sĩ cưỡi ngựa đánh hiệp sĩ đi bộ |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/monsters.png" width="56" alt=""> | **Quái vật** | Yêu tinh đánh hiệp sĩ |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/boss.png" width="56" alt=""> | **Trùm khổng lồ** | Hai chục hiệp sĩ đánh một con to như cái nhà |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/magic.png" width="56" alt=""> | **Đấu phép** | Hai phe, mỗi phe có vài pháp sư |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/tavern_brawl.png" width="56" alt=""> | **Đánh lộn quán rượu** | Ẩu đả có chai, ly, ghế bay tứ tung |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/aftermath.png" width="56" alt=""> | **Tàn cuộc** | Bãi chiến trường sau trận, không có ai |

<img src="media/market.webp" width="640" alt="Chợ phiên">

### Sạp hàng, bàn ghế và lửa trại

Đám đông nào cũng thêm được: mở tab **Đường đi và vùng**, tìm mục *Sạp hàng, bàn ghế*. Người bán, người ngồi có sẵn luôn và không tính vào *Số NPC*. Mũi tên dưới đất là mặt trước.

| | |
|---|---|
| **Sạp hàng** | Trái cây, bánh mì, cá, vải, gốm, vũ khí hoặc thuốc phép. Người trong đám đông ghé lại, ngó hàng, trả tiền rồi xách đi |
| **Bàn nhậu** | Sáu người nói chuyện, uống, lâu lâu cụng ly |
| **Thùng rượu** | Ba người đứng quanh |
| **Quầy rượu** | Có người rót rượu cho ai ghé, rảnh thì lau quầy. *Bồi bàn* lo mấy bàn xung quanh: khách giơ tay gọi, bồi tới ghi món, chờ rót ở quầy rồi bưng khay ra |
| **Đống lửa trại** | Tám người ngồi quanh lửa |
| **Nhạc công** | Gảy đàn |

*Kín chỗ* là bao nhiêu chỗ có người. Gặp nguy hiểm thì họ bỏ chạy, trong vùng sợ thì giơ tay, xong chuyện thì về chỗ ngồi lại. Có đánh lộn bên cạnh thì họ ngó. *Nâng ly!* 🔑 là cả quán giơ ly cùng lúc. *Uống nhiều* 🔑 là uống với cụng ly nhiều cỡ nào so với nói chuyện, để 0 thì chỉ ngồi tám.

*Trang phục* ở tab đầu là cho cả đám đông: *thời xưa*, hoặc thư mục skin của bạn. Có thêm model riêng thì model riêng vẫn được ưu tiên.

### Kỵ binh, pháp sư và trùm

Nằm trong phần chỉnh của từng phe, mục *Ngựa, phép thuật, trùm*, khi kiểu đánh là chiến trường:

| Cài đặt | |
|---|---|
| *Cưỡi ngựa* | Bao nhiêu người cưỡi ngựa xông trận, từ 0 tới 1. Giáo khắc chế ngựa |
| *Pháp sư* | Bao nhiêu người đánh bằng phép, từ 0 tới 1. Họ đứng phía sau như cung thủ |
| *Phép* | Đủ loại, hoặc chỉ lửa, băng, sét, hay hồi máu và khiên |
| *Số trùm* | Mấy người đầu của phe này to như cái nhà |
| *Trùm* | Con nào: ba con ogre, ba con golem |
| *Trang phục* | Ngoài mấy bộ cũ còn có dân thời xưa, pháp sư, yêu tinh, orc, bộ xương |

Ai thắng vẫn do bạn chọn. Trùm ở phe thắng thì không ai hạ được, ở phe thua thì sớm muộn cũng ngã.

### Sau trận đánh

*Tàn tích* 🔑 nằm trong mục *Trận đánh*. Để 0 là không có gì, để 1 là đầy bãi. Keyframe từ 0 lên 1 thì nó hiện dần trong lúc đang đánh.

## Khi có gì đó không ổn

| | |
|---|---|
| **Game không mở được** | Kiểm tra xem có đúng BBS FS 2.7 cho Minecraft 1.20.1 không, và đừng để BBS CML chung |
| **Bị lag** | Giảm *Số NPC* hoặc *Khoảng cách hiển thị*. Model chỉ gồm các khối, không dùng *weld* ở khuỷu tay và đầu gối, là nhẹ nhất vì cả đám được vẽ gộp chung |
| **Thư mục skin trống trơn** | Lần tới mở ra mà thư mục trống thì mod tự vẽ người mới |
| **NPC đứng trơ hoặc trượt đi mà chân không động** | Model không có animation nào tên quen thuộc. Tự chọn trong tab *Model* |
| **NPC kẹt vào nhà** | Chúng tự tìm đường vòng trong khoảng 25 block. Nếu vẫn kẹt thì chỗ đó không có lối nào rộng một block, hãy dời đường đi |
| **NPC lơ lửng hoặc chìm trong bảng chỉnh form** | Bảng đó luôn hiện sàn phẳng. Hãy xem trong film |
| **Vạch và box che tầm nhìn** | Chúng chỉ hiện khi đang chọn đám đông, và không bao giờ có trong video xuất ra. `F8` ẩn chúng cùng với gizmo |

Vẫn chưa được? [Mở một issue](https://github.com/krohski2007/BBS-Crowd/issues/new/choose) và đính kèm `latest.log`.
