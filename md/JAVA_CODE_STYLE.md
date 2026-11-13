# Java Code Style

Derived from my own recent code in `C:\programming\java\school` (`pal`, `alg`) and
`C:\programming\java\vs` (`netpaint`, `netpaint-remote`). Teammate-written code
(e.g. `netpaint-remote/.../network/Shared`) and generated/course-provided code
(`dbs/.../entities`, most of `pdv`) were intentionally ignored.

## Formatting

* Indentation: **4 spaces**, no tabs.
* Continuation indent: **4 spaces** (not 8).
* Braces: K&R / "Egyptian" — opening brace on the same line.
* Space after keywords and before braces: `if (x) {`, `for (...) {`, `while (true) {`.
* **Always use braces**, even for one-line bodies.
* Empty bodies are written inline: `{}` (e.g. `case UNKNOWN -> {}`, `public void preRender(...) {}`).
* Line length is soft; long argument lists are broken one argument per line with the closing
  parenthesis on its own line:

```java
return new Rect(
    x, y,
    this.relativeMesh.width(),
    this.relativeMesh.height()
);
```

## Blank lines and member grouping

Class members are grouped, and **groups are separated by three blank lines**. Members inside a
group are separated by a single blank line. Typical order:

1. Nested types (`interface`, `record`, `enum`, `static class`)
2. Constants (`static final`) and static helpers belonging to them
3. Instance fields
4. Constructors
5. Methods, themselves grouped by topic (getters, events, layout, ...)
6. `@Override` / interface implementations last, optionally under a `// InterfaceName` comment

```java
public class IntegerStream {
    public static final int EOF = -1;
    public static final int UNINITIALIZED = -2;



    protected int c = UNINITIALIZED;
    protected BufferedInputStream stream;

    public IntegerStream(InputStream inputStream) {
        this.stream = new BufferedInputStream(inputStream);
    }



    public boolean isExhausted() {
        return this.c == EOF;
    }
}
```

Inside methods, a blank line separates logical steps, and there is a blank line after a guard clause.

## Naming

* Classes, interfaces, records, enums: `PascalCase`, nouns (`Brush`, `Window`, `Problem`).
* Methods and variables: `camelCase`.
* Constants and enum values: `UPPER_SNAKE_CASE` (`COLOR_ACTIVE`, `TEXT_SIZE_NORMAL`, `PLAIN_TEXT`).
  Constant names go from general to specific (`COLOR_NORMAL`, `COLOR_DANGER`, `CONSOLE_LOG`).
* Booleans: `is*`, `has*`, `in*` (`isGoal`, `hasTag`, `inStack`).
* Boolean **setters / switches** use `do*`: `doPrintColor(boolean)`, `doMergeSameLogs(boolean)`,
  `doAlignX(false)`.
* Static factories: `from(...)`, `create*(...)`, `empty()`, `full()`, `snapshot()`.
* Packages are lower case (`cz.cvut.fel.pjv.ui.components`).
* Short names are fine in tight scopes / lambdas (`x`, `n`, `sb`, `i`).

## Variables and types

* Use **`var`** for local variables whenever the type is obvious from the right side
  (`var nodes = new Node[nodeCount];`, `var input = new Input(placeholder, type);`).
* Classic counted loops keep an explicit `int`: `for (int i = 0; i < n; i++)`.
  For-each loops use `var`: `for (var node : nodes)`.
* Fields that never change after construction are `final`.
* Use `float` literals with suffix (`0f`, `0.5f`) and casts like `(float) 16 / 10`.

## `this.`

Instance fields and instance methods are accessed through **`this.`** (`this.parent`,
`this.getContext()`), including inside constructors and getters. Static fields are qualified by
the class name when they are being assigned (`Console.level = level;`).

## Control flow

* Prefer **guard clauses / early returns** over nested `if`s:

```java
public GlobalContext getContext() {
    if (this.context != null) {
        return this.context;
    }

    if (this.parent == null) {
        return null;
    }

    this.context = this.parent.getContext();
    return this.context;
}
```

* `continue` early in loops instead of wrapping the body in an `if`.
* Use **switch expressions** with `->` (and `yield` for blocks) rather than `case:`/`break`.
* Use pattern matching for `instanceof` (`if (event instanceof CanvasEvent canvasEvent)`).

## Language features

* Modern Java: `record`s for plain data carriers, `enum`s with constructor parameters,
  nested `interface`s with `static` helper methods, method references (`Builder::collect`).
* Small functional interfaces are declared as **nested types** of the class that uses them
  (`Input.Builder`, `Input.Filter`, `Event.Listener`, `Network.PacketListener`).
* Fluent APIs: setters that configure an object return `this`, and call chains are written one
  call per line:

```java
var label = new Box(color)
    .set(Attribute.OUTLINE_COLOR, color)
    .setProperty(BRUSH_COLOR_PROPERTY, color)
    .setLayout(new Layout()
        .width(SIZE)
        .height(SIZE));
```

* Constructor overloads delegate with `this(...)`.
* `toString()` is written as concatenation with one field per line:

```java
return "Edge{" +
    "cost=" + cost +
    ", target=" + target.label +
    '}';
```

## Imports

1. Project / third-party imports
2. blank line
3. `java.*` / `javax.*`
4. blank line
5. `import static ...`

Wildcard imports are acceptable when many classes from one package are used
(`cz.cvut.fel.pjv.ui.components.*`, `java.util.*`).

## Comments and documentation

* Javadoc only where behaviour is not obvious; usually a single sentence without a trailing period:

```java
/**
 * Bind self to given GlobalContext and propagate it all children
 */
```

* `@return` / `@param` tags only when they add information.
* HTML (`<p>`, `<strong>`, `<ol>`) is used in Javadoc for longer notes / known caveats.
* `//` line comments label field groups or sections (`// Tarjan's alg`, `// Animatable`).
* No author / license headers in files.

## Error handling

* Fall back gracefully instead of crashing (e.g. read `System.in` when a test file is missing).
* Log through a small project-level logger (`Console.error(...)`) rather than `printStackTrace`.
* Return `null` / sentinel values (`-1`, `EOF`) for "not found" in low-level code; check them with
  guard clauses.
