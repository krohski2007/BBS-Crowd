# BBS Crowd

Crowd addon for [BBS FS](https://github.com/Wemppy4/bbs-fs): fill your films with NPCs that walk, chat and panic, without keyframing every single one.

> 🚧 **Test version.** It works, but hasn't been used for a real film yet. Back up your films first, and please [report what breaks](https://github.com/krohski2007/BBS-Crowd/issues).

- **Minecraft:** 1.20.1 (Fabric)
- **Requires:** BBS FS 2.7. It is not made for BBS CML or the original BBS mod

## What it does

- A crowd is **one replay** in your film. Pick it from the form list, under *Crowd*
- **Routes:** curved paths through points that you move with the gizmo or keyframes
- **Areas:** bounds to stay in, places to avoid, a place to gather at, and danger to run away from
- NPCs wear **any BBS form** you have. Every model gets its own animations for idle, walk, run, talk, panic and watch, with speed and fade
- They stop to **chat** with each other, look around, and move on
- They stand on blocks, climb steps and don't walk through walls
- *Run*, *Gather*, *Panic*, the number of NPCs and their speed can be **keyframed**
- The same crowd **every time** you scrub or render. Another seed gives another crowd

## How to use it

1. Add a replay to your film and pick *Street*, *Square* or *Audience* from *Crowd*
2. Press *Edit*. The *Models* tab is where you add your models and choose their animations
3. The *Routes and areas* tab adds points and boxes. Click one in the preview to move it
4. For an explosion: add *Danger*, turn it off, and keyframe its *Enabled* at the right moment

Good to know:

- Every NPC is a whole model, so a big crowd costs as much as that many replays. Lower *Render distance* if it gets slow
- In the form editor NPCs walk on a flat floor. They follow the ground only in a film
- Changing blocks in the film doesn't make NPCs walk differently on their own in the middle of it

## Building

The addon needs BBS FS in your local Maven repository:

```
git clone -b 1.20.1 https://github.com/Wemppy4/bbs-fs
cd bbs-fs
./gradlew publishToMavenLocal
```

Then run `./gradlew build` here. `./gradlew runSmoke` plays through the addon in the game and takes pictures of it.

---

## Tiếng Việt

Addon tạo đám đông cho BBS FS: thêm người đi lại, nói chuyện, hoảng loạn vào phim mà không cần keyframe từng NPC.

> 🚧 **Bản thử nghiệm.** Đã chạy được nhưng chưa dùng cho phim thật. Hãy sao lưu film trước, và [báo lỗi ở đây](https://github.com/krohski2007/BBS-Crowd/issues).

- **Minecraft:** 1.20.1 (Fabric)
- **Cần có:** BBS FS 2.7. Không dành cho BBS CML hay bản BBS gốc

### Cách dùng

1. Thêm một replay vào film, chọn *Phố đi bộ*, *Quảng trường* hoặc *Khán giả* trong mục *Đám đông*
2. Bấm *Sửa*. Tab *Model* để thêm model của bạn và chọn animation cho đứng, đi, chạy, nói chuyện, hoảng loạn, đứng xem
3. Tab *Đường đi và vùng* để thêm điểm và box. Bấm vào chúng trong khung xem trước để di chuyển
4. Muốn có vụ nổ: thêm *Nguy hiểm*, tắt nó đi, rồi keyframe mục *Bật* đúng lúc nổ

Lưu ý:

- Mỗi NPC là một model đầy đủ, nên đám đông lớn sẽ nặng như chừng đó replay. Bị lag thì giảm *Khoảng cách hiển thị*
- Trong bảng chỉnh form, NPC đi trên sàn phẳng. Chỉ trong film chúng mới bám theo mặt đất
- Đổi *Seed* là ra đám đông khác, cùng seed thì lần nào cũng y hệt

## License

[MIT](LICENSE)
