# Tests

These play the mod on real servers and clients. They run on Linux, and need Python 3.11 and JDK 17, 21 and 25. A Minecraft account is never needed.

The clients run on a virtual screen, without a graphics card. On Ubuntu, they need this:

```bash
sudo apt-get install -y xvfb libegl1 libegl-mesa0 libgl1-mesa-dri libopenal1
```

```bash
pip install pillow
```

Then start with the servers:

```bash
python3 test/run.py server
```

| Command | What it does |
|---|---|
| `server` | Builds every jar with the self-test in it, and runs each one on a real server with Farmer's Delight, where that exists. Fake players taste, lose pets, set tables and go through several nights. |
| `boot` | Starts and stops a clean server with each release jar. Run `./gradlew build` first. Also checks that no test code got into them. |
| `client` | Opens a real client for every version, walks past everything the mod draws, and takes a picture of it. |
| `gallery` | Takes new pictures for the README, in 1920x1080. |

Add names to run only a part, such as `python3 test/run.py server 1.21.1-neoforge 26.4-fabric`. Servers run two at a time. On a smaller machine, use `--jobs 1`.

The Forge jar for 1.20.1 is tested on both Forge and NeoForge, so `server` and `boot` have one setup more than there are jars.

Running a server means that you accept the [Minecraft EULA](https://aka.ms/MinecraftEULA).

Everything ends up in `build/test`, and the logs and pictures in `build/test/results`. A run ends with "Everything passed." or with a list of what failed. Look at the pictures yourself: the script only notices when something breaks, not when it looks wrong. Each client has sheets with twelve pictures on one page.

## Adding a test

- Rules and behavior go in [`server/SelfTest.java`](server/SelfTest.java). Call `check("what should be true", condition, details)` in an existing test, or add a new one to `main()`. Use `until(...)` to wait for something, with a generous limit, and never rely on luck.
- Things you can see go in [`client/Shots.java`](client/Shots.java). Each `step` does something and waits a number of ticks. `shot("name")` takes the picture.

The test code follows the same Stonecutter rules as the mod, and is written as the 1.21.1 NeoForge version. It is not part of `src`, so it never ends up in a release: `run.py` adds it to copies of the project.

Farmer's Delight has no release for NeoForge on 26.x yet, so there the servers and clients use vanilla food.
