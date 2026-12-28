| Records | Implementation | Build (ms, median) | Lookup (ns/op, median) |
|--------:|----------------|-------------------:|-----------------------:|
| 10 | ArrayList scan | 0.006 | 463 |
| 10 | HashMap | 0.003 | 281 |
| 1,000 | ArrayList scan | 0.237 | 3,255 |
| 1,000 | HashMap | 0.503 | 187 |
| 100,000 | ArrayList scan | 14.151 | 537,057 |
| 100,000 | HashMap | 47.103 | 202 |
