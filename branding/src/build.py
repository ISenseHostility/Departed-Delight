"""Regenerate every picture: python3 build.py"""
import time

import make_banner
import make_guests
import make_headers
import make_logo
import make_textures

if __name__ == "__main__":
    for mod in (make_textures, make_logo, make_guests, make_headers, make_banner):
        t = time.time()
        mod.main()
        print(f"{mod.__name__:14} {time.time() - t:4.1f}s")
