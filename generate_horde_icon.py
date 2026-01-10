import PIL.Image as Image
import os

# 定义路径
target_dir = "hardcore_tree_overhaul/src/main/resources/assets/hardcore_tree_overhaul/textures/mob_effect"
target_file = os.path.join(target_dir, "horde.png")

# 确保目录存在
if not os.path.exists(target_dir):
    os.makedirs(target_dir)

def generate_zombie_icon():
    # 创建一个 18x18 的透明画布 (状态效果图标标准大小)
    img = Image.new('RGBA', (18, 18), (0, 0, 0, 0))
    pixels = img.load()

    # 僵尸配色方案
    skin = (74, 173, 80, 255)      # #4aad50 僵尸绿
    dark_skin = (59, 125, 63, 255) # 较深的绿色 (阴影)
    eye = (46, 48, 51, 255)        # 眼睛深灰色
    
    # 绘制脸部底色 (中间 12x12 区域)
    for x in range(3, 15):
        for y in range(3, 15):
            pixels[x, y] = skin

    # 绘制眼睛 (Minecraft 僵尸眼睛通常在面部中间偏上)
    # 左眼
    pixels[5, 7] = eye
    pixels[6, 7] = eye
    # 右眼
    pixels[11, 7] = eye
    pixels[12, 7] = eye

    # 绘制鼻子/嘴部的阴影点
    pixels[8, 11] = dark_skin
    pixels[9, 11] = dark_skin

    # 保存文件
    img.save(target_file)
    print(f"成功生成僵尸头图标: {target_file}")

if __name__ == "__main__":
    try:
        generate_zombie_icon()
    except Exception as e:
        print(f"生成失败: {e}")
