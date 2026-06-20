from PIL import Image
import numpy as np

TARGET_COLOR = (0x31, 0x2C, 0x51)  # exact purple_900 = #312C51

img = Image.open(r"C:\Users\Ayyan LapTop\Desktop\Balencio\app\src\main\res\drawable\balencio_logo_dark.png").convert("RGB")
data = np.array(img, dtype=np.int32)

# Sample the background color from the top-left corner
bg_r, bg_g, bg_b = data[0, 0]
print(f"Detected background color: R={bg_r}, G={bg_g}, B={bg_b} (#{bg_r:02X}{bg_g:02X}{bg_b:02X})")

# Replace all pixels within tolerance 40 of the detected bg color with exact #312C51
tolerance = 40
r, g, b = data[:,:,0], data[:,:,1], data[:,:,2]
mask = (
    (np.abs(r - bg_r) <= tolerance) &
    (np.abs(g - bg_g) <= tolerance) &
    (np.abs(b - bg_b) <= tolerance)
)

data[mask] = [TARGET_COLOR[0], TARGET_COLOR[1], TARGET_COLOR[2]]
print(f"Replaced {mask.sum()} pixels to #312C51")

result = Image.fromarray(data.astype(np.uint8), "RGB")
out = r"C:\Users\Ayyan LapTop\Desktop\Balencio\app\src\main\res\drawable\balencio_logo_dark.png"
result.save(out, "PNG")
print(f"Saved to: {out}")
