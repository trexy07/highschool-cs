from PIL import Image


## makes list of rgb binary values from an image


# og version
# pixels = list(img.getdata())
# for pixel in pixels:
#     r, g, b = pixel[:3]
#     value = (r << 16) | (g << 8) | b
#     print(f"{value:024b}")
#     with open("pixel_values.txt", "a") as f:
#         f.write(f"{value:024b}\n")


# Open the BMP image
# img = Image.open("New Project (2).bmp")
img = Image.open("gizmo.png")
width, height = img.size

pixels = list(img.getdata())
pixel_3d = []
for y in range(height):
    row = []
    for x in range(width):
        idx = y * width + x
        pixel = pixels[idx]
        # Handle RGB and RGBA
        if len(pixel) == 4:
            r, g, b, a = pixel
        else:
            r, g, b = pixel[:3]
            a = 255
        row.append([r, g, b, a])
    pixel_3d.append(row)

# print(pixel_3d)

with open("pixel_values.txt", "w") as f:
    f.write(str(pixel_3d))