from PIL import Image
import numpy as np
import glob

TARGET_COLOR = (0xF7, 0xF5, 0xF2)  # #F7F5F2

images = [
    r"C:\Users\Ayyan LapTop\Desktop\Balencio\app\src\main\res\drawable\onboarding_shops.png",
    r"C:\Users\Ayyan LapTop\Desktop\Balencio\app\src\main\res\drawable\onboarding_orders.png",
    r"C:\Users\Ayyan LapTop\Desktop\Balencio\app\src\main\res\drawable\onboarding_resellers.png"
]

for img_path in images:
    img = Image.open(img_path).convert("RGB")
    data = np.array(img, dtype=np.int32)

    # Replace white and near-white pixels with TARGET_COLOR
    tolerance = 15
    r, g, b = data[:,:,0], data[:,:,1], data[:,:,2]
    mask = (
        (r >= 255 - tolerance) &
        (g >= 255 - tolerance) &
        (b >= 255 - tolerance)
    )

    data[mask] = [TARGET_COLOR[0], TARGET_COLOR[1], TARGET_COLOR[2]]
    print(f"Replaced {mask.sum()} pixels in {img_path}")

    result = Image.fromarray(data.astype(np.uint8), "RGB")
    result.save(img_path, "PNG")

print("Done blending backgrounds!")
