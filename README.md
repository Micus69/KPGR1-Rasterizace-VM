# KPGR1 Rasterization

Computer graphics coursework for KPGR1 at the University of Hradec Králové.
The project is a Java Swing application for drawing, filling, clipping, and
editing geometric shapes.

## Implemented features

- Interactive line drawing with a blue preview while dragging.
- Pixel-by-pixel line rasterization using Bresenham's algorithm.
- Shift snapping to horizontal, vertical, and 45-degree diagonal directions.
- Interactive polygon construction and mouse editing.
- Scan-line polygon fill using the even–odd rule.
- Seed fill using four-connected neighbors and either background-color or
  boundary-color mode.
- Cohen–Sutherland line clipping against a rectangular window.
- Sutherland–Hodgman polygon clipping against a convex pentagon. A concave
  polygon can produce multiple separate contours.
- Canvas reset with the **C** key.

## Running the application

1. Open the project in IntelliJ IDEA.
2. Select JDK 23 as the project SDK. JDK 21 also works if you set both the project
   SDK and language level to 21.
3. Open [`Main.java`](src/Main.java) and run `Main.main()`.

## Controls

The application starts in polygon mode with clipping enabled.

| Control | Polygon mode | Line mode |
| --- | --- | --- |
| Left mouse button | Add a vertex on release. The third vertex closes the outline. Each subsequent vertex is inserted between the endpoints of the nearest edge at the chosen mouse position. Drag to preview the insertion. | Drag to preview a line segment and release to draw it. |
| Right-click | Start seed fill at the clicked position when the mouse is released without dragging. | Start seed fill at the clicked position. |
| Right mouse drag | Move the vertex closest to where the drag began. Clipping and scan-line fill update as the vertex moves. | — |
| **Shift** while dragging | — | Snap the line to a horizontal, vertical, or 45-degree diagonal direction. |
| **C** | Clear the drawing and fills, and cancel any active mouse gesture. | Clear the drawing and fills, and cancel any active mouse gesture. |

In polygon mode, the gray pentagon marks the clipping window. The original
polygon outline appears in light gray, the clipped outline in black, and the
insertion preview in blue. The orange fill shows the clipped interior when
scan-line fill is enabled.

In line mode, the gray rectangle marks the clipping window. Clipping applies
to both the preview and the confirmed segment. The program keeps the original
endpoints and clips the segment when drawing it.

## Drawing settings

Change these settings in [`DrawingPanel.java`](src/ui/DrawingPanel.java) and
run the application again.

| Setting | Behavior |
| --- | --- |
| `polygonMode` | Set to `true` for polygon mode or `false` for line mode. |
| `lineClippingEnabled` | Enables rectangular clipping in line mode. |
| `polygonClippingEnabled` | Enables clipping against the convex pentagon in polygon mode. |
| `scanLineFillEnabled` | Enables automatic scan-line filling in polygon mode. Disable it to try background-color seed fill inside a polygon. |
| `fillMode` | Selects `BACKGROUND_COLOR` or `BOUNDARY_COLOR` for seed fill. |

## Source structure

| Location | Responsibility |
| --- | --- |
| [`src/Main.java`](src/Main.java) | Opens the Swing application window. |
| [`src/model`](src/model) | Stores points, line segments, and polygon vertices. |
| [`src/render`](src/render) | Contains line rasterization and fill algorithms. `BresenhamLineRasterizer` implements the `LineRasterizer` interface used by `DrawingPanel`. |
| [`src/clip`](src/clip) | Contains the Cohen–Sutherland and Sutherland–Hodgman clipping algorithms. |
| [`src/ui`](src/ui) | Handles the canvas, mouse and keyboard input, and Shift snapping. |