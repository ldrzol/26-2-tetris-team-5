"""
학습한 신경망(4 -> 64 -> 64 -> 1)의 숫자를 Java가 읽을 수 있는 txt로 꺼낸다.

weights.txt : 한 줄에 숫자 하나, 총 4,545줄
  순서: 1층 weight(64x4) -> 1층 bias(64) -> 2층 weight(64x64) -> 2층 bias(64)
        -> 3층 weight(1x64) -> 3층 bias(1)
  weight 는 [출력 칸][입력 칸] 순서 (출력 칸 하나에 들어가는 입력 숫자들이 이어서 나온다)
check.txt   : 검증용 입력 5개와 파이썬이 계산한 점수 (나중에 Java 결과와 비교)

사용법 (training 폴더에서):
  python export_weights.py my_models_best/best_2607_398
"""
import sys

import torch
from torch import nn

from src.deep_q_network import DeepQNetwork

model_path = sys.argv[1] if len(sys.argv) > 1 else "my_models_best/best_2607_398"
torch.serialization.add_safe_globals([DeepQNetwork, nn.Sequential, nn.Linear, nn.ReLU])
model = torch.load(model_path, weights_only=True, map_location="cpu")
model.eval()

layers = [model.conv1[0], model.conv2[0], model.conv3[0]]

count = 0
with open("weights.txt", "w", encoding="utf-8") as f:
    for layer in layers:
        for value in layer.weight.detach().flatten().tolist():
            f.write(f"{value:.9g}\n")
            count += 1
        for value in layer.bias.detach().tolist():
            f.write(f"{value:.9g}\n")
            count += 1
print("weights.txt:", count, "개")

# 입력 순서는 학습 때와 같다: [지운 줄, 구멍, 울퉁불퉁함, 높이 합]
samples = [
    [0, 0, 0, 0],
    [1, 0, 3, 40],
    [0, 2, 8, 45],
    [4, 0, 2, 20],
    [0, 5, 15, 120],
]
with torch.no_grad():
    outputs = model(torch.tensor(samples, dtype=torch.float32)).flatten().tolist()

with open("check.txt", "w", encoding="utf-8") as f:
    f.write("lines,holes,bumpiness,height,score\n")
    for sample, out in zip(samples, outputs):
        f.write(",".join(str(v) for v in sample) + f",{out:.9g}\n")
        print(sample, "->", round(out, 4))