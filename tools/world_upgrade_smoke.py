"""Save a fixture on the previous released JAR and reopen that world in GitHub Actions."""

import argparse
import gzip
import hashlib
import os
from pathlib import Path
import shutil
import struct

from ci.serene_seasons import download, install_loader, install_mod, running
from recovery_smoke import nbt_string, old_skills_file


RELEASE = "https://github.com/Sollarix-Software/mcfriend-advanced/releases/download"
DIGESTS = {
    "fabric-1.16.5": "3c1d75ae0514d261027905b57feddd53e35f484f501dd15e02c93c9f8d643cfe",
    "forge-1.16.5": "4a28793d259915597e961779f590b1daa74fc331623ba44b5e35e8b7cb98316a",
    "forge-1.20.1": "fbe949cabf74ac3a36e2ee60fb060073fc75c15b3dec0dce46409d88eef38c0f",
    "neoforge-1.20.1": "a8b3ede4e72f9b9bacab84ce4c14f7ce10d15e6fbdd2b5065f90e249e8cb7be6",
    "fabric-1.21.1": "fab644a6f507b11e1a9558130109b41175ac2bf2a13c0ec6b6b934eb948f2dcd",
    "forge-1.21.1": "db88a21a82bfaea1f269908b812cf7a99602005063287f800a95c161239c64a3",
    "neoforge-1.21.1": "392fdc6ba5b3798b8b30d0699305ba5f4ea5695749bc7af964bea0b2b2698c26"
}
OLD_DIGESTS = {
    "fabric-1.16.5": "d44164f9b278f5eeccd7abacbaec8cb6fcc11c0b7bae332ed7e28d4d43cefe56",
    "forge-1.16.5": "26551963703d05226d0b3922eb84c3ceba341e0c81499370c2ef26991113a704",
    "forge-1.20.1": "456eec615207b7765c6e9f2f529a025e2be2db87f7805e0034033e2134f8105d",
    "neoforge-1.20.1": "120eee5aef7a2d72402c29d1863aa5b10235aaf39603c4ac2cdd0adc27cd91d5",
    "fabric-1.21.1": "5f2750026ac1ffbd83f7ac428c3a6dff789a69616d01a6e19c1ad4420a1aa53d",
    "forge-1.21.1": "4c888d04323e5a605d2b4a7a930d98745faf335e3a77dc6f06f8ea23d55c58e0",
    "neoforge-1.21.1": "7d29cfbb28ee5065ebfb5e96ffc7191053175f2d3c9c18c96df84ad8828bfaa4",
}
DATA_VERSIONS = {"1.16.5": 2586, "1.20.1": 3465, "1.21.1": 3955}
SKILLS = ("borya.и1", "borya.bag_2")
LIVED = 36000
SPENT = 2
WORLD = "ci-upgrade"
ENTITY = "@e[type=mcfriend:borya,tag=ci_upgrade,limit=1]"
HOME = '"чей":[I;1,2,3,4],x:5.0d,z:5.0d,"низ":100,"верх":110'


def fixture(minecraft):
    def item(name, count):
        base = f'id:"minecraft:{name}"'
        if minecraft == "1.21.1":
            return f"{base},count:{count}" if count != 1 else base
        return f"{base},Count:{count}b"

    tier = "HOME" if minecraft == "1.16.5" else "ДОМ"
    home = f'{{"ступень":"{tier}",{HOME}}}'
    # A duplicate of the held tool is intentionally moved to the spare slot in live ticks.
    bag = f'[{{"Место":12b,{item("diamond", 7)}}},{{"Место":33b,{item("arrow", 13)}}}]'
    hand_items = f'[{{{item("wooden_axe", 1)}}},{{}}]'
    return {"HOME": f'"Дом":{home}', "BAG": f'"Мешок":{bag}', "HELD_TOOL": f"HandItems:{hand_items}"}


def death_drop_check(server, minecraft, phase):
    def stack(count):
        amount = f"count:{count}" if minecraft == "1.21.1" else f"Count:{count}b"
        return 'Item:{id:"minecraft:diamond",' + amount + '}'

    def owner(number):
        return f",McFriendDeathOwner:[I;0,0,0,{number}]" if number else ""

    if phase == "after":
        for count, player in ((20, 167), (30, 167), (3, 168), (5, None)):
            data = 'Tags:["ci_drop"],NoGravity:1b,PickupDelay:2000s,' + stack(count) + owner(player)
            server.send(f"summon minecraft:item 10.5 110 10.5 {{{data}}}")
    for count, player in ((50, 167), (3, 168), (5, None)):
        selector = f'@e[type=minecraft:item,tag=ci_drop,nbt={{{stack(count)}{owner(player)}}},limit=1]'
        condition = f"if entity {selector}"
        if player is None:
            condition += f" unless data entity {selector} McFriendDeathOwner"
        server.condition(condition, f"CI_DROP_{count}_{phase.upper()}")


def armor_check(server):
    """Check actual Mob armor damage after the 1.20.1 save has been reopened."""
    server.send(f"item replace entity {ENTITY} armor.feet with minecraft:iron_boots")
    server.send(f"item replace entity {ENTITY} armor.head with minecraft:iron_helmet{{Damage:164}}")
    server.send(f"item replace entity {ENTITY} armor.chest with minecraft:iron_chestplate{{Unbreakable:1b}}")
    server.condition(f'if data entity {ENTITY} ArmorItems[3].tag{{Damage:164}}', "CI_ARMOR_READY")
    server.send(f"damage {ENTITY} 4 minecraft:mob_attack")
    server.condition(f'if data entity {ENTITY} ArmorItems[0].tag{{Damage:1}} '
                     f'if data entity {ENTITY} ArmorItems[2].tag{{Unbreakable:1b,Damage:0}} '
                     f'unless data entity {ENTITY} ArmorItems[3].id', "CI_ARMOR_WEAR_OK")


def legacy_active_companion(server):
    """Run the restored companion on a dedicated server after the save assertions."""
    server.send("time set day")
    server.send(f"data merge entity {ENTITY} {{NoAI:0b,NoGravity:0b,Invulnerable:0b}}")
    server.condition(f"if entity {ENTITY} unless entity {ENTITY[:-1]},nbt={{NoAI:1b}}]",
                     "CI_LIVE_BRAIN_ENABLED")
    server.send("scoreboard objectives add ci_clock dummy")

    def wait_ticks(ticks):
        # Count game ticks, including on slow CI hosts where wall time is unreliable.
        marker = f"CI_LIVE_TICKS_{ticks}"
        server.send("execute store result score start ci_clock run time query gametime")
        for _ in range(90):
            server.send("execute store result score now ci_clock run time query gametime")
            server.send("scoreboard players operation now ci_clock -= start ci_clock")
            server.send(f"execute if score now ci_clock matches {ticks}.. if entity {ENTITY} run say {marker}")
            try:
                server.await_log(marker, 1, announcement=True)
                return
            except RuntimeError:
                if server.process.poll() is not None:
                    raise
        raise RuntimeError(f"Companion did not survive {ticks} ticks")

    wait_ticks(100)
    server.send(f"effect give {ENTITY} minecraft:instant_damage 1 6 true")
    server.condition(f'if entity {ENTITY[:-1]},nbt={{"Погиб":1b}}]', "CI_LIVE_FAINT")
    server.send("borya wakeup")
    server.condition(f'if entity {ENTITY[:-1]},nbt={{"Погиб":0b}}]', "CI_LIVE_AWAKE")
    wait_ticks(150)
    server.condition(f'if entity {ENTITY[:-1]},nbt={{CompanionScarf:"cyan","Погиб":0b}}]',
                     "CI_LIVE_SCARF")


def skills_checkpoint(path):
    data = gzip.decompress(path.read_bytes())
    # Match the named tags in the fixture, including NBT type and key length.
    for skill in SKILLS:
        if nbt_string(skill) not in data:
            raise RuntimeError(f"Saved skill is missing: {skill}")
    for kind, field, fmt in ((3, "очкиБориВзято", ">i"), (4, "прожито", ">q")):
        name = bytes((kind,)) + nbt_string(field)
        offset = data.index(name) + len(name)
        value, = struct.unpack_from(fmt, data, offset)
        if kind == 3 and value != SPENT:
            raise RuntimeError(f"Spent skill points changed: {value}")
        if kind == 4:
            print(f"Saved lived ticks: {value}", flush=True)
            return value


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", choices=sorted(set(DIGESTS) | {"fabric-1.20.1"}))
    parser.add_argument("jar", type=Path)
    parser.add_argument("directory", type=Path)
    parser.add_argument("--baseline", choices=("1.0.8", "1.0.9"), default="1.0.9")
    args = parser.parse_args()
    digests = OLD_DIGESTS if args.baseline == "1.0.8" else DIGESTS
    directory = args.directory.resolve()
    target = args.target
    loader, minecraft = target.split("-", 1)
    mods = directory / "mods"
    mods.mkdir(parents=True)
    data = directory / WORLD / "data"
    old_skills_file(data, DATA_VERSIONS[minecraft], SKILLS, LIVED, SPENT)

    if target == "fabric-1.20.1":
        # Neither historical release shipped this target. Seed a legacy fixture and
        # verify two independent restarts with the actual candidate under Java 17.
        baseline = args.jar
        print("Fabric 1.20.1: fixture round trip with the candidate JAR", flush=True)
    else:
        baseline_name = f"mcfriend-{args.baseline}-{minecraft}-{loader}.jar"
        baseline = directory / baseline_name
        download(f"{RELEASE}/v{args.baseline}/{baseline_name}", baseline)
        if hashlib.sha256(baseline.read_bytes()).hexdigest() != digests[target]:
            raise RuntimeError(f"Unexpected digest for {baseline_name}")

    jdk = "JAVA_HOME_8_X64" if target == "forge-1.16.5" else "JAVA_HOME_17_X64" if minecraft == "1.20.1" else None
    java = "java"
    if jdk:
        java_bin = Path(os.environ[jdk]) / "bin"
        os.environ["PATH"] = str(java_bin) + os.pathsep + os.environ["PATH"]
        java = str(java_bin / "java")
    command = install_loader(directory, target, java)
    if target == "fabric-1.16.5":
        install_mod(directory, "fabric-api", "0.42.0+1.16", loader, minecraft)
    elif loader == "fabric":
        version = "0.92.6+1.20.1" if minecraft == "1.20.1" else "0.116.15+1.21.1"
        download(f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{version}/fabric-api-{version}.jar",
                 mods / "fabric-api.jar")

    (directory / "eula.txt").write_text("eula=true\n", encoding="ascii")
    (directory / "user_jvm_args.txt").write_text("-Xmx2G\n", encoding="ascii")
    (directory / "server.properties").write_text(
        f"online-mode=false\nserver-ip=127.0.0.1\nserver-port=0\nlevel-name={WORLD}\n"
        "level-type=flat\nview-distance=4\nspawn-monsters=false\n",
        encoding="ascii",
    )

    last_progress = LIVED
    for phase, jar in (("before", baseline), ("after", args.jar), ("reopen", args.jar)):
        print(f"{target} {phase}: {jar.name} sha256:{hashlib.sha256(jar.read_bytes()).hexdigest()}", flush=True)
        shutil.copy2(jar, mods / "mcfriend.jar")
        with running(directory, command, phase) as server:
            if phase == "before":
                server.send("forceload add 0 0")
                ready = "if block 5 100 5 minecraft:air" if minecraft == "1.16.5" else "if loaded 5 101 5"
                server.condition(ready, "CI_UPGRADE_CHUNK_READY")
                server.send("fill 0 100 0 15 100 15 minecraft:stone")
                server.send("setworldspawn 5 101 5")
                server.send("gamerule spawnRadius 0")
                server.send("gamerule doMobSpawning false")
                attributes = 'NoAI:1b,NoGravity:1b,PersistenceRequired:1b,Tags:["ci_upgrade"]'
                state = ",".join(fixture(minecraft).values())
                server.send(f"summon mcfriend:borya 5.5 101 5.5 {{{attributes},{state}}}")
            server.condition(f"if entity {ENTITY}", f"CI_UPGRADE_ENTITY_{phase.upper()}")
            if minecraft in ("1.20.1", "1.21.1") and phase != "before":
                death_drop_check(server, minecraft, phase)
            if phase == "after":
                # A malformed record must not claim a position or shadow the legacy B format.
                broken = ('HomeRepair:{Paused:1b,PendingBlast:[{B:"minecraft:stone"}],'
                          'Crater:[{P:17L},{P:17L,B:"minecraft:stone"}],'
                          'Structure:[{P:17L,B:"minecraft:dirt"},{P:18L,S:{Name:"minecraft:oak_planks"}}]}')
                server.send(f"data merge entity {ENTITY} {{{broken}}}")
            if phase != "before":
                plan = ('HomeRepair:{Crater:[{P:17L,S:{Name:"minecraft:stone"}}],'
                        'Structure:[{P:18L,S:{Name:"minecraft:oak_planks"}}]}')
                server.condition(f"if entity {ENTITY[:-1]},nbt={{{plan}}}]", f"CI_REPAIR_PLAN_{phase.upper()}")
                server.condition(f"unless data entity {ENTITY} HomeRepair.PendingBlast[0] "
                                 f"unless data entity {ENTITY} HomeRepair.Crater[1] "
                                 f"unless data entity {ENTITY} HomeRepair.Structure[1]",
                                 f"CI_REPAIR_PLAN_COUNT_{phase.upper()}")
            # Inject a missing item before a valid stack, plus a duplicate and a bad slot.
            # The first readable stack stays usable. Invalid entries survive exactly once.
            count = "count:2" if minecraft == "1.21.1" else "Count:2b"
            missing = f'{{"Место":12b,id:"ci_missing:keepsake",{count}}}'
            duplicate = f'{{"Место":12b,id:"minecraft:emerald",{count}}}'
            unplaced = f'{{id:"minecraft:stone",{count}}}'
            invalid = f'{{"Место":127b,id:"minecraft:stick",{count}}}'
            wrong_tool = f'{{"Место":27b,id:"minecraft:gold_ingot",{count}}}'
            reserved = f'{{"Место":0b,id:"minecraft:lapis_lazuli",{count}}}'
            oversized_count = "count:70" if minecraft == "1.21.1" else "Count:70b"
            oversized = f'{{"Место":2b,id:"minecraft:cobblestone",{oversized_count}}}'
            unreadable = [missing, duplicate, invalid, unplaced, wrong_tool, oversized]
            # A valid vanilla item in a free slot must not be stripped of data from another loader.
            if target == "fabric-1.20.1":
                capabilities = '{"Место":3b,id:"minecraft:redstone",Count:2b,ForgeCaps:{"ci:charge":123}}'
                unreadable.append(capabilities)
                if phase == "after":
                    server.send(f'data modify entity {ENTITY} "Мешок" append value {capabilities}')
            if phase == "after":
                server.send(f'data merge entity {ENTITY} {{CompanionScarf:"cyan"}}')
                for op, record in (("prepend", missing), ("append", duplicate), ("append", invalid),
                                   ("append", unplaced), ("prepend", reserved), ("prepend", wrong_tool),
                                   ("append", oversized)):
                    server.send(f'data modify entity {ENTITY} "Мешок" {op} value {record}')
            if phase != "before":
                server.condition(f'if entity {ENTITY[:-1]},nbt={{CompanionScarf:"cyan"}}]', f"CI_SCARF_{phase.upper()}")
                server.condition(f'if entity {ENTITY[:-1]},nbt={{"Мешок":[{reserved}]}}]', f"CI_BAG_RESERVED_{phase.upper()}")
                recovery = f'"МешокВосстановление":[{",".join(unreadable)}]'
                server.condition(f"if entity {ENTITY[:-1]},nbt={{{recovery}}}]", f"CI_BAG_RECOVERY_{phase.upper()}")
                server.condition(f'unless data entity {ENTITY} "МешокВосстановление"[{len(unreadable)}]',
                                 f"CI_BAG_COUNT_{phase.upper()}")
                if target == "fabric-1.20.1":
                    server.condition(f'unless data entity {ENTITY} "Мешок"[{{id:"minecraft:redstone"}}]',
                                     f"CI_BAG_FOREIGN_DATA_{phase.upper()}")
            if minecraft in ("1.16.5", "1.20.1") and phase != "before":
                order = ('CraftingOrder:{Owner:[I;0,0,0,167],Item:"minecraft:piston",Quantity:2,'
                         'Produced:1,Heat:17,Cancelled:0b,Supplies:[{id:"minecraft:iron_ingot",Count:3b}],'
                         'Products:[{id:"minecraft:piston",Count:1b}]}')
                if minecraft == "1.16.5":
                    order = ('CraftingOrder:{Owner:[I;0,0,0,167],Item:"minecraft:baked_potato",Quantity:2,'
                             'Produced:1,Heat:19800,Cancelled:0b,Supplies:[{id:"minecraft:bucket",Count:1b}],'
                             'Products:[{id:"minecraft:baked_potato",Count:1b}]}')
                if phase == "after":
                    server.send(f"data merge entity {ENTITY} {{{order}}}")
                server.condition(f"if entity {ENTITY[:-1]},nbt={{{order}}}]", f"CI_ORDER_{phase.upper()}")
                gift = 'pendingGift:{id:"minecraft:poppy",Count:1b},giftOfferUntil:9000000L,apologyUntil:70000L'
                if minecraft == "1.16.5":
                    gift = ('FriendshipGift:{id:"minecraft:apple",Count:3b},FriendshipRecipient:[I;0,0,0,167],'
                            'FriendshipGiftUntil:9000000L,FriendshipApologyUntil:70000L,'
                            'FriendshipForgiveUntil:80000L,RescueOwner:[I;0,0,0,167],'
                            'RescueSlot0:{id:"minecraft:diamond",Count:1b},'
                            'RescueSlot1:{id:"minecraft:iron_ingot",Count:17b},'
                            'RescueSlot2:{id:"minecraft:stone",Count:64b}')
                if phase == "after":
                    server.send(f"data merge entity {ENTITY} {{{gift}}}")
                server.condition(f"if entity {ENTITY[:-1]},nbt={{{gift}}}]", f"CI_FRIENDSHIP_{phase.upper()}")
            server.send(f"data get entity {ENTITY}")
            for marker, fragment in fixture(minecraft).items():
                server.condition(f"if entity {ENTITY[:-1]},nbt={{{fragment}}}]", f"CI_UPGRADE_{marker}_{phase.upper()}")
            if target == "fabric-1.16.5" and phase == "after":
                server.condition(f"if entity {ENTITY[:-1]},x=5.5,y=101,z=5.5,distance=..0.01,nbt={{NoAI:1b}}]",
                                 "CI_UPGRADE_CLIENT_FIXTURE")
            if minecraft == "1.20.1" and phase == "reopen":
                armor_check(server)
            if minecraft == "1.16.5" and phase == "reopen":
                legacy_active_companion(server)

        progress = skills_checkpoint(data / "mcfriend_skills.dat")
        if progress <= last_progress:
            raise RuntimeError(f"{target} {phase}: saved lived time did not advance from {last_progress} to {progress}")
        last_progress = progress
        if target == "fabric-1.16.5" and phase == "after":
            # Copy only after clean shutdown. The dedicated reopen exercises movement,
            # fainting and revival, while the client must read the stationary save.
            shutil.copytree(directory / WORLD, directory / "ci-upgrade-client")

    print(f"CI_WORLD_UPGRADE_OK {target}", flush=True)


if __name__ == "__main__":
    main()
