import csv
import glob
import os
import struct

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.ticker import FuncFormatter
from tensorboardX.proto import event_pb2

HERE = os.path.dirname(os.path.abspath(__file__))
CSV_PATH = os.path.join(HERE, "비교_20판_Java.csv")
TRAIN_DIR = os.path.join(HERE, "..", "tensorboard_best")
CAP = 3000
BLOCKS = "놓은 블록"
OLD, NEW = "기존 AI (휴리스틱)", "신경망 AI"

plt.rcParams["font.family"] = "Malgun Gothic"
plt.rcParams["axes.unicode_minus"] = False

BLUE, BLUE_LIGHT, ORANGE = "#2a78d6", "#b7d3f6", "#eb6834"
INK, INK2, GRID, SURFACE, NEUTRAL = "#0b0b0b", "#52514e", "#e4e3df", "#fcfcfb", "#d5d4cf"
COLOR = {OLD: ORANGE, NEW: BLUE}


def new_axes(size, grid="y"):
    fig, ax = plt.subplots(figsize=size, facecolor=SURFACE)
    ax.set_facecolor(SURFACE)
    for side in ("top", "right"):
        ax.spines[side].set_visible(False)
    for side in ("left", "bottom"):
        ax.spines[side].set_color(GRID)
    ax.tick_params(colors=INK2, length=0)
    ax.grid(axis=grid, color=GRID, linewidth=0.8)
    ax.set_axisbelow(True)
    return fig, ax


def save(fig, name):
    fig.tight_layout()
    fig.savefig(os.path.join(HERE, name), dpi=150, facecolor=SURFACE)
    plt.close(fig)
    print("저장:", name)


games = {}
with open(CSV_PATH, encoding="utf-8-sig") as f:
    for row in csv.DictReader(f):
        games.setdefault(row["AI"], []).append(row)
old, new = games[OLD], games[NEW]
assert [r["seed"] for r in old] == [r["seed"] for r in new], "시드 순서가 다르다"

# 1) 20판 비교: 같은 블록 순서에서 몇 블록까지 버텼나 ---------------------------
fig, ax = new_axes((10.5, 5.4))
xs = range(1, len(old) + 1)
for x, a, b in zip(xs, old, new):
    ax.plot([x + 0.16, x - 0.16], [int(a[BLOCKS]), int(b[BLOCKS])], color=NEUTRAL, linewidth=2, zorder=1)
ax.scatter([x - 0.16 for x in xs], [int(r[BLOCKS]) for r in new], s=80, color=BLUE, edgecolors=SURFACE, linewidths=2, zorder=2, label=NEW)
ax.scatter([x + 0.16 for x in xs], [int(r[BLOCKS]) for r in old], s=60, color=ORANGE, marker="D", edgecolors=SURFACE, linewidths=1.2, zorder=3, label=OLD)
done = {n: sum(r["끝까지 버팀"] == "O" for r in games[n]) for n in (OLD, NEW)}
ax.set_title(f"같은 블록 순서 20판: 신경망 AI는 {done[NEW]}판, 기존 AI는 {done[OLD]}판을 끝까지 버팀",
             color=INK, fontsize=14, loc="left", pad=34)
ax.legend(frameon=False, loc="lower left", bbox_to_anchor=(0, 1.0), ncol=2, labelcolor=INK2, borderaxespad=0.2)
ax.set_xticks(list(xs))
ax.set_ylim(0, CAP * 1.06)
ax.yaxis.set_major_formatter(FuncFormatter(lambda v, _: f"{int(v):,}"))
ax.set_xlabel("판 번호 (시드 5000~5019)", color=INK2)
ax.set_ylabel("버틴 블록 수 (최대 3,000)", color=INK2)
save(fig, "그래프1_20판비교.png")

# 2) 승률: 더 오래 버틴 쪽이 승리, 둘 다 3,000블록까지 버티면 무승부 -------------
win = sum(int(b[BLOCKS]) > int(a[BLOCKS]) for a, b in zip(old, new))
lose = sum(int(b[BLOCKS]) < int(a[BLOCKS]) for a, b in zip(old, new))
draw = len(old) - win - lose
fig, ax = new_axes((10.5, 3.0), grid="x")
left = 0
for count, label, color, ink in [(win, "신경망 승", BLUE, "#ffffff"), (draw, "무승부 (둘 다 끝까지)", NEUTRAL, INK),
                                 (lose, "기존 AI 승", ORANGE, INK)]:
    if count:
        ax.barh([0], [count], left=left, height=0.5, color=color, edgecolor=SURFACE, linewidth=2)
        ax.text(left + count / 2, 0, f"{label}\n{count}판", ha="center", va="center", color=ink, fontsize=12)
    left += count
ax.set_title(f"신경망 vs 기존 AI 20판: {win}승 {draw}무 {lose}패", color=INK, fontsize=14, loc="left", pad=12)
ax.set_yticks([])
ax.set_xticks([0, 5, 10, 15, 20])
ax.set_xlim(0, len(old))
ax.set_xlabel("판 수  (더 오래 버틴 쪽이 승리, 둘 다 3,000블록까지 버티면 무승부)", color=INK2)
ax.spines["left"].set_visible(False)
save(fig, "그래프2_승률.png")

# 3) 한 수 계산 시간 (Java) -------------------------------------------------------
fig, ax = new_axes((10.5, 3.2), grid="x")
# 판마다 블록 수가 다르므로, 모든 수를 합쳐서 평균을 낸다 (AiCompare 가 출력한 값과 같은 방식)
avg = {n: sum(float(r["한 수 평균 ms(Java)"]) * int(r[BLOCKS]) for r in games[n])
       / sum(int(r[BLOCKS]) for r in games[n]) for n in (OLD, NEW)}
for y, name in [(1, OLD), (0, NEW)]:
    ax.barh([y], [avg[name]], height=0.45, color=COLOR[name])
    slow = max(float(r["한 수 최대 ms(Java)"]) for r in games[name])
    ax.text(avg[name] + 0.006, y, f"{avg[name]:.3f} ms  (가장 느린 한 수 {slow:.1f} ms)", va="center", color=INK, fontsize=11)
ax.set_yticks([1, 0], [OLD, NEW], color=INK, fontsize=11)
ax.set_xlim(0, max(avg.values()) * 1.75)
ax.set_ylim(-0.5, 1.5)
ax.set_title("한 수 계산 시간: 느려졌지만 어려움의 동작 간격 250 ms보다 훨씬 짧음", color=INK, fontsize=14, loc="left", pad=12)
ax.set_xlabel("한 수를 고르는 평균 시간 (ms, Java, 20판의 모든 수 평균)", color=INK2)
save(fig, "그래프3_계산시간.png")

# 4) 학습 곡선 -------------------------------------------------------------------
path = sorted(glob.glob(os.path.join(TRAIN_DIR, "events.*")))[-1]
lines = {}
with open(path, "rb") as f:
    while True:
        head = f.read(12)
        if len(head) < 12:
            break
        body = f.read(struct.unpack("Q", head[:8])[0])
        f.read(4)
        event = event_pb2.Event()
        event.ParseFromString(body)
        for v in event.summary.value:
            if v.tag in ("Train/Cleared lines", "Train/Cleared_lines"):
                lines[event.step] = v.simple_value
steps = sorted(lines)
ys = [lines[s] for s in steps]
WIN = 50
mean = [sum(ys[max(0, i - WIN + 1):i + 1]) / len(ys[max(0, i - WIN + 1):i + 1]) for i in range(len(ys))]
fig, ax = new_axes((10.5, 5.6))
ax.scatter(steps, ys, s=6, color=BLUE_LIGHT, linewidths=0, label="한 판 결과")
ax.plot(steps, mean, color=BLUE, linewidth=2, label=f"최근 {WIN}판 평균")
ax.axvline(2000, color=INK2, linestyle=(0, (4, 4)), linewidth=1)
ax.text(1985, 330, "무작위 탐험을 줄여 가는 구간 끝\n(2,000판)", color=INK2, fontsize=10, ha="right")
for step, name, off, ha in [(1335, "쉬움에 쓰는 모델 (1,335판)", (-8, 14), "right"),
                            (2607, "보통·어려움에 쓰는 모델 (2,607판)", (0, 12), "center")]:
    ax.scatter([step], [lines[step]], s=70, color=BLUE, edgecolors=SURFACE, linewidths=2, zorder=3)
    ax.annotate(name, (step, lines[step]), textcoords="offset points", xytext=off, ha=ha, color=INK, fontsize=10)
ax.set_title("DQN 학습 곡선: 판이 지날수록 한 판에 지운 줄", color=INK, fontsize=14, loc="left", pad=12)
ax.set_xlabel("학습한 판 수", color=INK2)
ax.set_ylabel("한 판에 지운 줄 (학습 때 최대 1,000블록)", color=INK2)
ax.set_ylim(-15, 450)
ax.xaxis.set_major_formatter(FuncFormatter(lambda v, _: f"{int(v):,}"))
ax.legend(frameon=False, loc="upper left", labelcolor=INK2)
save(fig, "그래프4_학습곡선.png")
print(f"{win}승 {draw}무 {lose}패")
