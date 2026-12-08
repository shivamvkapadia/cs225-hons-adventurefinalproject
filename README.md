# CS 225 Honors Adventure Project

**Name:** Shivam Vipul Kapadia
**NetID:** svk7
**UIN:** 657499458

## What the game is

You wake up in an old house. Somewhere to the south there's a grue, and it's hungry. Your job is to find it something to eat before it decides you'll do. There's a raw egg lying around, but the grue won't eat it raw. You'll need to find a pan, cook the egg in the kitchen, and bring it to the grue.

## How to run it

From this folder:

```
clojure -M:run
```

To run the tests:

```
clojure -M:test
```

## The map

```
 pantry      garden      study
   |           |           |
 kitchen --- hallway --- library
               |
             foyer
               |
           grue pen
```

You start in the foyer. The hallway connects most of the house. The garden and study are dead ends, and the grue pen is south of the foyer.

## Commands

- Move: `n`, `s`, `e`, `w`, or `north`, `go north`, etc.
- `look` shows the room description again, plus the exits
- `examine egg` (or `x egg`) describes an item
- `i` or `inventory` shows what you're carrying
- `take egg` and `drop egg` pick things up and put them down
- `cook egg` fries the egg (you need to be in the kitchen with the pan)
- `feed grue` gives the grue the egg
- `help` lists the commands, `quit` exits

## Walkthrough

1. You start in the foyer. There's a raw egg on the floor, so grab it with `take egg`.
2. Go `n` to the hallway, then `w` into the kitchen. There's a stove here, but nothing to cook with yet.
3. Go `n` into the pantry and `take pan`.
4. Go `s` back to the kitchen and `cook egg`. The raw egg turns into a fried egg.
5. Head back with `e` (hallway) and `s` (foyer), then `s` again into the grue pen.
6. Type `feed grue`. The grue eats the egg, burps, and falls asleep. You win.

Shortest path: `take egg`, `n`, `w`, `n`, `take pan`, `s`, `cook egg`, `e`, `s`, `s`, `feed grue` (11 moves).

If you try things in the wrong order, the game tells you what's missing. For example, cooking without the pan says "You need something to cook the egg in," and feeding the grue the raw egg just makes it look offended.

There are a couple of optional things to find too. The cookbook in the library and the note in the study both give hints if you `examine` them, and there's a flower in the garden that doesn't do anything but is nice to have.

## How it meets the requirements

- **8 rooms:** foyer, grue pen, hallway, kitchen, pantry, garden, library, study
- **An object that transforms:** the raw egg becomes a fried egg when you cook it
- **An action with that object to win:** feeding the fried egg to the grue
- **Required verbs:** n/s/e/w (also north, go north, etc.), look, examine, i/inventory, take, drop, quit
- **`-main` starts the game** and it runs with `clojure -M:run`

## How the code is set up

Everything is in `src/adventure/core.clj`. The whole game is one map with three parts: `:rooms`, `:items`, and `:adventurer`. When you type a command, `canonicalize` turns it into keywords, and `respond` uses `match` to call the right function. Each function prints what happened and returns a new version of the state, and the loop in `-main` keeps going until you win or quit.
