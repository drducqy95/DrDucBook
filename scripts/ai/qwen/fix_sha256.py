# -*- coding: utf-8 -*-
path = 'app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt'
with open(path, 'r', encoding='utf-8') as f:
    c = f.read()

target = 'sizeBytes = 678_400L,\n                )'
if target not in c:
    target = 'sizeBytes = 678_400L,\r\n                )'
c = c.replace(target, target.replace('\n', '\n                    sha256 = "",\n').replace('\r\n', '\r\n                    sha256 = "",\r\n'))

target = 'sizeBytes = 278_321_152L,\n                )'
if target not in c:
    target = 'sizeBytes = 278_321_152L,\r\n                )'
c = c.replace(target, target.replace('\n', '\n                    sha256 = "",\n').replace('\r\n', '\r\n                    sha256 = "",\r\n'))

target = 'sizeBytes = 1_283L,\n                )'
if target not in c:
    target = 'sizeBytes = 1_283L,\r\n                )'
c = c.replace(target, target.replace('\n', '\n                    sha256 = "",\n').replace('\r\n', '\r\n                    sha256 = "",\r\n'))

target = 'sizeBytes = 11_421_892L,\n                )'
if target not in c:
    target = 'sizeBytes = 11_421_892L,\r\n                )'
c = c.replace(target, target.replace('\n', '\n                    sha256 = "",\n').replace('\r\n', '\r\n                    sha256 = "",\r\n'))

with open(path, 'w', encoding='utf-8') as f:
    f.write(c)
print('Fixed sha256 in ExternalAssetCatalog.kt')
