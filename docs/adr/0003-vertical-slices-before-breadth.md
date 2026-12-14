# Build vertical slices before expanding module breadth

> 中文版本：[0003-vertical-slices-before-breadth.zh-CN.md](0003-vertical-slices-before-breadth.zh-CN.md)

Each phase starts with one runnable path from reusable component API through auto-configuration to a consuming sample. Broader horizontal module coverage follows only after the slice is verified. This keeps public APIs constrained by real consumer usage and avoids stabilizing components before their integration boundaries are understood.
