<p align="center"><img src="banner.jpg" alt="BBS Crowd"></p>

# Hướng dẫn

[English](GUIDE.md) · **Tiếng Việt** · [Về trang chính](../README.vi.md)

1. [Thêm đám đông](#1-thêm-đám-đông)
2. [Chọn model và animation](#2-chọn-model-và-animation)
3. [Chỉ chỗ cho NPC đi](#3-chỉ-chỗ-cho-npc-đi)
4. [Chỉnh cách sinh hoạt](#4-chỉnh-cách-sinh-hoạt)
5. [Tạo sự kiện bằng keyframe](#5-tạo-sự-kiện-bằng-keyframe)
6. [Khi có gì đó không ổn](#khi-có-gì-đó-không-ổn)

## 1. Thêm đám đông

<img src="media/film-vi.webp" alt="Đám đông trong film editor">

Thêm một replay vào film, bấm *Chọn*, rồi tìm mục **Đám đông**. Có ba mẫu để bắt đầu:

| | |
|---|---|
| **Phố đi bộ** | NPC đi theo một đường có ba điểm |
| **Quảng trường** | NPC đi loanh quanh trong một box |
| **Khán giả** | NPC đứng quanh một chỗ và nhìn vào đó |

Ba mẫu chỉ khác nhau ở cài đặt, nên sau này đổi qua lại được. Đám đông di chuyển theo replay như mọi form khác. Khi chưa thêm model thì ai cũng là dân làng của Minecraft.

Bấm *Chỉnh sửa* để mở đám đông. Ba tab đầu tiên bên phải là của addon.

## 2. Chọn model và animation

<img align="right" src="media/models-vi.webp" width="300" alt="Tab Model">

**Model** là tab thứ hai.

- `+` để thêm model, `-` để xóa model đang chọn
- *Chọn* để lấy bất kỳ form nào bạn có trong BBS
- *Tần suất* là model đó xuất hiện nhiều cỡ nào so với các model khác. Đặt 3 và 1 thì cái đầu đông gấp ba
- *Cỡ* để phóng to hoặc thu nhỏ model

Mỗi model có animation riêng cho từng việc NPC làm:

| Hành động | Là lúc | Tự nhận nếu animation tên là |
|---|---|---|
| `idle` | đứng yên | idle, stand, standing |
| `walk` | đi | walk, walking, running |
| `run` | chạy | run, sprint, sprinting |
| `talk` | nói chuyện | talk, talking, chat, speak |
| `panic` | hoảng loạn | panic, scared, flee |
| `watch` | đứng xem | watch, watching, cheer |

`animation.farmer.walk` cũng được tính là `walk`. Tên khác thì bấm vào hành động rồi chọn animation trong danh sách. Model thiếu animation nào thì addon lấy cái gần nhất: hoảng loạn dùng `run`, chạy dùng `walk` nhanh hơn, nói chuyện và đứng xem dùng `idle`.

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
| *Tới cuối* | NPC quay lại, đi lại từ đầu, hoặc đi vòng tròn |
| *Hai chiều* | NPC đi cả hai chiều, ai cũng đi bên phải |
| *Đường cong* | Đường cong mượt thay vì đường thẳng |

*Đi lại từ đầu* làm NPC nhảy về điểm đầu, nên hãy để hai đầu đường ngoài khung hình.

**Vùng** có bốn loại:

| | Vùng | NPC làm gì |
|---|---|---|
| 🟩 | **Phạm vi** (Bounds) | Chỉ ở trong này |
| 🟧 | **Vùng cấm** (Avoid) | Đi vòng qua |
| 🟨 | **Vùng tụ tập** (Gather) | Kéo tới đây và nhìn vào giữa khi bật *Tụ tập* |
| 🟥 | **Nguy hiểm** (Danger) | Bỏ chạy khỏi đây khi nó đang bật |

Chọn một vùng để đổi kích thước. Riêng nguy hiểm có *Bán kính*, tức là đứng cách bao xa thì vẫn hoảng.

## 4. Chỉnh cách sinh hoạt

<img align="right" src="media/crowd-vi.webp" width="300" alt="Tab Đám đông">

**Đám đông** là tab đầu tiên.

| Cài đặt | |
|---|---|
| *Số NPC* | Có bao nhiêu NPC, nhiều nhất là 300 |
| *Đi theo đường* | Bấm để đổi sang đi loanh quanh hoặc đứng tại chỗ |
| *Seed* | Đổi số là ra đám đông khác. Nút bên cạnh chọn số giùm bạn |
| *Chạy* 🔑 | Chạy thay vì đi, và không dừng lại nói chuyện |
| *Tụ tập* 🔑 | Kéo tới vùng tụ tập gần nhất |
| *Hoảng loạn* 🔑 | Tất cả hoảng loạn chạy tán loạn |
| *Đi bộ*, *Chạy* 🔑 | Tốc độ, tính bằng block mỗi giây |
| *Độ lệch* | NPC nhanh chậm khác nhau bao nhiêu |
| *Animation* 🔑 | Tốc độ của mọi animation |
| *Độ nhiều chuyện* 🔑 | Hay dừng lại tám cỡ nào. 0 là không bao giờ |
| *Ngắn nhất*, *Dài nhất* | Một cuộc nói chuyện kéo dài mấy giây |
| *Số người* | Tối đa bao nhiêu NPC trong một nhóm nói chuyện |
| *Nghỉ chân* 🔑 | Hay dừng lại nhìn quanh cỡ nào |

🔑 là keyframe được, *Số NPC* cũng vậy.

Trong mục **Khác** có khoảng cách giữa các NPC, độ lệch chiều cao, khoảng cách hiển thị, bóng và *Bám mặt đất*.

Nếu chân bị trượt trên đất, chỉnh *Animation* tới khi bước chân khớp với tốc độ đi.

<br clear="right">

## 5. Tạo sự kiện bằng keyframe

<img src="media/keyframes-vi.webp" alt="Keyframe bật nguy hiểm">

**Của cả đám đông:** chọn replay rồi mở mục có biểu tượng hình người cạnh timeline. Các track *Hoảng loạn*, *Tụ tập*, *Chạy*… nằm ở đó.

**Của điểm và vùng:** chọn chúng trong *Body parts* hoặc bấm vào chúng trong khung xem trước. Track của chúng nằm trong mục có biểu tượng khối vuông, và cũng di chuyển được bằng keyframe.

Làm một vụ nổ như trong hình:

1. Thêm **Nguy hiểm** vào chỗ nổ và chỉnh *Bán kính*
2. Chọn nó trong *Body parts* (tên là *Danger*) và mở mục có khối vuông
3. Ở track `enabled`, đặt một keyframe tắt ở tick 0 và một keyframe bật ở tick nổ
4. Sau đó tắt lại nếu muốn mọi người bình tĩnh và đi tiếp

Addon không tạo ra vụ nổ. Bạn tự thêm bằng particle, block hoặc thứ gì bạn quen dùng.

> [!TIP]
> Khi có hai nhóm làm hai việc khác nhau, ví dụ người trên phố và người ở quảng trường, hãy dùng hai replay riêng.

## Khi có gì đó không ổn

| | |
|---|---|
| **Game không mở được** | Kiểm tra xem có đúng BBS FS 2.7 cho Minecraft 1.20.1 không, và đừng để BBS CML chung |
| **Bị lag** | Giảm *Số NPC* hoặc *Khoảng cách hiển thị*. Model đơn giản cũng nhẹ hơn nhiều |
| **NPC đứng trơ hoặc trượt đi mà chân không động** | Model không có animation nào tên quen thuộc. Tự chọn trong tab *Model* |
| **NPC kẹt vào nhà** | Chúng không tự tìm đường vòng. Dời đường đi hoặc cho nó hẹp lại |
| **NPC lơ lửng hoặc chìm trong bảng chỉnh form** | Bảng đó luôn hiện sàn phẳng. Hãy xem trong film |
| **Vạch và box che tầm nhìn** | Chúng chỉ hiện khi đang chọn đám đông, và không bao giờ có trong video xuất ra. `F8` ẩn chúng cùng với gizmo |

Vẫn chưa được? [Mở một issue](https://github.com/krohski2007/BBS-Crowd/issues/new/choose) và đính kèm `latest.log`.
