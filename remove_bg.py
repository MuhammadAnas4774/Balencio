from PIL import Image
from collections import deque

def remove_bg(filepath):
    img = Image.open(filepath).convert("RGBA")
    width, height = img.size
    pixels = img.load()
    
    bg_color = pixels[0, 0]
    
    def match(p, ref, tol=30):
        return abs(p[0]-ref[0]) <= tol and abs(p[1]-ref[1]) <= tol and abs(p[2]-ref[2]) <= tol

    visited = set()
    queue = deque([(0,0), (width-1,0), (0,height-1), (width-1,height-1)])
    
    while queue:
        x, y = queue.popleft()
        if (x, y) in visited:
            continue
        visited.add((x, y))
        
        if match(pixels[x,y], bg_color):
            pixels[x,y] = (255, 255, 255, 0)
            if x > 0 and (x-1, y) not in visited: queue.append((x-1, y))
            if x < width-1 and (x+1, y) not in visited: queue.append((x+1, y))
            if y > 0 and (x, y-1) not in visited: queue.append((x, y-1))
            if y < height-1 and (x, y+1) not in visited: queue.append((x, y+1))
            
    img.save(filepath, "PNG")
    print("Background removed.")

remove_bg(r"app\src\main\res\drawable\ic_empty_shop.png")
