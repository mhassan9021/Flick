#!/bin/sh
# Makes the Debian package from a built program.
# Usage: build-deb.sh <program> <output folder> [<folder with libmpv.so.2 and its libraries>]
# With the third argument the package carries its own video engine, so it behaves the
# same on every distribution; without it, the distribution's libmpv is used.
set -eu
here="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)"
top="$here/../.."
program="$(realpath "$1")"
out="$2"
libs="${3:-}"
version="$(sed -n 's/^version = "\(.*\)"/\1/p' "$top/Cargo.toml" | head -n 1)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
root="$work/root"
home="$root/usr/lib/flick"

# the program sits beside its libraries; /usr/bin has a link to it
install -Dm755 "$program" "$home/bin/flick"
strip "$home/bin/flick"
mkdir -p "$root/usr/bin"
ln -s ../lib/flick/bin/flick "$root/usr/bin/flick"
install -Dm644 "$here/flick.desktop" "$root/usr/share/applications/flick.desktop"
install -Dm644 "$here/io.github.mhassan9021.Flick.metainfo.xml" "$root/usr/share/metainfo/io.github.mhassan9021.Flick.metainfo.xml"
for icon in "$top"/assets/icons/*.png; do
    n="$(basename "$icon" .png)"
    install -Dm644 "$icon" "$root/usr/share/icons/hicolor/${n}x${n}/apps/flick.png"
done
mkdir -p "$root/usr/share/man/man1"
gzip -9n < "$here/flick.1" > "$root/usr/share/man/man1/flick.1.gz"
doc="$root/usr/share/doc/flick"
install -Dm644 "$top/../LICENSE" "$doc/copyright"
printf 'flick (%s) stable; urgency=medium\n\n  * See https://github.com/mhassan9021/Flick/releases\n\n -- Flick <noreply@github.com>  %s\n' "$version" "$(date -uR -d "@${SOURCE_DATE_EPOCH:-$(date +%s)}")" | gzip -9n > "$doc/changelog.gz"

engine="libmpv2 | libmpv1"
if [ -n "$libs" ]; then
    mkdir -p "$home/lib"
    cp -a "$libs"/. "$home/lib/"
    find "$home/lib" -type f -exec chmod 644 {} +
    engine=""
    if [ -d "$here/licences" ]; then cp -r "$here/licences" "$doc/"; fi
fi

# the distribution packages that hold the libraries used from the system
mkdir -p "$work/debian"
printf "Source: flick\n\nPackage: flick\nArchitecture: amd64\n" > "$work/debian/control"
set -- "$home/bin/flick"
if [ -n "$libs" ]; then
    for f in "$home"/lib/*; do [ -L "$f" ] || set -- "$@" "$f"; done
fi
depends="$(cd "$work" && dpkg-shlibdeps -O --ignore-missing-info -l"$home/lib" "$@" 2>"$work/shlibs.log" | sed -n 's/^shlibs:Depends=//p')"
[ -n "$depends" ] || { cat "$work/shlibs.log" >&2; exit 1; }
# dpkg-shlibdeps also names the packages of libraries carried here, and later releases
# no longer have some of those: keep only what is really taken from the system
objdump -p "$@" | sed -n 's/^ *NEEDED *//p' | sort -u | while read -r lib; do
    [ -e "$home/lib/$lib" ] || dpkg -S "*/$lib" 2>/dev/null | cut -d: -f1
done | sort -u > "$work/used"
depends="$(echo "$depends" | tr ',' '\n' | sed 's/^ *//' | while read -r d; do
    if grep -qxF "${d%% *}" "$work/used"; then printf '%s, ' "$d"; fi
done | sed 's/, $//')"
# opened at run time, so not seen above: the window (Wayland, X11, Vulkan or OpenGL)
depends="$depends, libwayland-client0, libxkbcommon0, libxkbcommon-x11-0, libvulkan1, libegl1, libgl1, fontconfig, ca-certificates"
[ -z "$engine" ] || depends="$depends, $engine"

mkdir -p "$root/DEBIAN"
cat > "$root/DEBIAN/control" <<CONTROL
Package: flick
Version: $(echo "$version" | sed 's/-/~/')
Architecture: amd64
Maintainer: Flick <noreply@github.com>
Installed-Size: $(du -sk "$root/usr" | cut -f1)
Depends: $depends
Recommends: pulseaudio-utils | alsa-utils, mesa-vulkan-drivers, pkexec | policykit-1, xdg-utils, xdg-desktop-portal, fonts-noto-color-emoji
Suggests: ffmpeg, yt-dlp
Section: video
Priority: optional
Homepage: https://github.com/mhassan9021/Flick
Description: An independent video player
 Flick plays the video streams directly, and it needs
 no Google account. Live streams can be rewound, sponsor reads are skipped, and
 subscriptions, groups and history stay on this computer.
CONTROL
for when in postinst postrm; do install -m755 "$here/postinst.sh" "$root/DEBIAN/$when"; done
find "$root" -type d -exec chmod 755 {} +
(cd "$root" && find usr -type f -exec md5sum {} + > DEBIAN/md5sums && chmod 644 DEBIAN/md5sums)
mkdir -p "$out"
dpkg-deb --root-owner-group -Zxz --build "$root" "$out/flick_${version}_amd64.deb"
