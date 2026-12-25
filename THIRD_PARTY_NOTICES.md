# Third-party notices

## ByeDPI and Zaprett Android integration

The ByeDPI engine and its Android integration are derived from CherretGit/zaprett-app (GPL-3.0), which in turn integrates hufrea/byedpi. The upstream Zaprett source revision used for this port is 681ec6794e6e1e106d51f2d195b6055ed579fd36. The Rust JNI bridge and VPN service have been adapted for DropDPI; changes are marked in this repository.

## hev-socks5-tunnel

The TUN-to-SOCKS5 bridge is included as a Git submodule from heiher/hev-socks5-tunnel at commit 55108950c85d1d824f37be997455982c3b5be5d9. It is licensed under Apache-2.0. Its nested submodules are fetched recursively by the build workflow.

The ByeDPI source submodule is pinned to hufrea/byedpi commit e2684772fbda45f2ff4fc220922a010370534216. Consult the license file in that submodule for its terms.

This combined application build includes GPL-3.0-covered components. The GPL-3.0 license text is included as LICENSE.
