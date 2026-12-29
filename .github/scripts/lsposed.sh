#!/usr/bin/env bash
set -euo pipefail

source_repo=SenyFish/MiFocusAllowlist
target_repo=Xposed-Modules-Repo/io.github.senyfish.mifocus
tag=${2:?缺少发布标签}

fail() {
  echo "::error::$*" >&2
  exit 1
}

[[ "$tag" =~ ^([1-9][0-9]*)-([0-9]+\.[0-9]+\.[0-9]+)$ ]] || fail "发布标签应为 <版本号>-<版本名>"
code=${BASH_REMATCH[1]}
version=${BASH_REMATCH[2]}
apk="PoJing-$version.apk"

download() {
  gh release view "$tag" -R "$source_repo" --json tagName,isDraft,isPrerelease,body > source.json
  jq -e --arg tag "$tag" '.tagName == $tag and (.isDraft or .isPrerelease | not)' source.json >/dev/null ||
    fail "只能同步已公开的正式版 $tag"
  jq -r '.body' source.json > notes.md
  gh api -H "Accept: application/vnd.github.raw+json" "repos/$source_repo/contents/README.md?ref=$tag" > source-readme.md
  gh release download "$tag" -R "$source_repo" -p "$apk" -p "$apk.sha256"
  sha256sum "$apk" | diff -u "$apk.sha256" -
}

verify() {
  export PATH="$ANDROID_HOME/build-tools/37.0.0:$PATH"
  local cert=b68d1aedcfb01c88656322ecb81b937ec930f60a295a3e561424f596d238083e
  sha256sum "$apk" | diff -u "$apk.sha256" -
  apksigner verify --print-certs "$apk" | grep -F "certificate SHA-256 digest: $cert"
  zipalign -c -P 16 4 "$apk"
  aapt dump badging "$apk" | grep -F "package: name='io.github.senyfish.mifocus' versionCode='$code' versionName='$version'"
  unzip -p "$apk" META-INF/xposed/java_init.list | tr -d '\r' | grep -Fx 'io.onefish.mifocus.FocusHooks'
  unzip -p "$apk" META-INF/xposed/scope.list | tr -d '\r' | grep -Fx 'com.xiaomi.misettings'
}

# 列表包含草稿。查询失败不能当作尚未发布。
find_release() {
  gh api --paginate "repos/$target_repo/releases?per_page=100" |
    jq -cs --arg tag "$tag" '[.[][] | select(.tag_name == $tag)] |
      if length > 1 then error("同一标签存在多个 Release") else .[0] end'
}

check_asset() {
  local file=$1 digest
  digest=$(sha256sum "$file")
  jq -e --arg file "$file" --arg digest "sha256:${digest%% *}" \
    'any(.assets[]; .name == $file and .state == "uploaded" and .digest == $digest)' >/dev/null ||
    fail "模块仓库的 $file 缺失或摘要不一致，拒绝覆盖"
}

# 只提取面向使用者的内容。模块仓库没有源文件，代码链接须回到源码仓库。
sync_readme() {
  local path="repos/$target_repo/contents/README.md" current expected updated
  sed -E \
    -e '/<!-- source-only -->/,/<!-- \/source-only -->/d' \
    -e '/href="#自动发布"|workflows\/release.yml\/badge.svg|^\[(actions|sync)\]:/d' \
    -e "s|href=\"https://github.com/$source_repo/releases/latest\"|href=\"https://github.com/$target_repo/releases/latest\"|g" \
    -e "s|shields.io/github/v/release/$source_repo|shields.io/github/v/release/$target_repo|g" \
    -e "s#^(\[(build|rules|entry)\]: )([^:]+)\$#\1https://github.com/$source_repo/blob/main/\3#" \
    source-readme.md > module-readme.md
  expected=$(git hash-object module-readme.md)
  current=$(gh api "$path" --jq .sha)
  if [[ "$current" == "$expected" ]]; then
    echo "模块仓库 README 已是最新"
    return
  fi
  updated=$(base64 -w0 module-readme.md | gh api --method PUT "$path" \
    -f message="同步破境 $version 使用说明" -f sha="$current" -F content=@- --jq .content.sha)
  [[ "$updated" == "$expected" ]] || fail "模块仓库 README 校验失败"
  echo "已同步模块仓库 README"
}

publish() {
  local release latest file make_latest=true
  local -a missing=()
  sha256sum "$apk" | diff -u "$apk.sha256" -
  latest=$(gh release view -R "$target_repo" --json tagName --jq .tagName)
  if [[ "$latest" =~ ^([0-9]+)- ]] && (( BASH_REMATCH[1] > code )); then
    make_latest=false
  fi

  release=$(find_release)
  if [[ "$release" == null ]]; then
    # gh 先上传两份附件再公开，标签指向模块仓库默认分支。
    gh release create "$tag" "$apk" "$apk.sha256" -R "$target_repo" \
      --title "$version" --notes-file notes.md --latest="$make_latest"
  elif jq -e '.draft' <<<"$release" >/dev/null; then
    # 只续传与本次发布匹配的草稿，已有附件必须逐个核对。
    jq -e --arg version "$version" '.name == $version and (.prerelease | not)' <<<"$release" >/dev/null &&
      [[ "$(jq -r '.body' <<<"$release" | tr -d '\r')" == "$(tr -d '\r' < notes.md)" ]] ||
      fail "模块仓库的同名草稿与源码发布不符，拒绝发布"
    for file in "$apk" "$apk.sha256"; do
      if jq -e --arg file "$file" 'any(.assets[]; .name == $file)' <<<"$release" >/dev/null; then
        check_asset "$file" <<<"$release"
      else
        missing+=("$file")
      fi
    done
    if (( ${#missing[@]} )); then
      gh release upload "$tag" -R "$target_repo" "${missing[@]}"
    fi
    gh release edit "$tag" -R "$target_repo" --draft=false --latest="$make_latest"
  fi

  gh release view "$tag" -R "$target_repo" --json name,url,isDraft,isPrerelease,assets,body > published.json
  jq -e --arg version "$version" '.name == $version and (.isDraft or .isPrerelease | not)' published.json >/dev/null ||
    fail "模块仓库未发布正式版 $tag"
  check_asset "$apk" < published.json
  check_asset "$apk.sha256" < published.json
  [[ "$(jq -r '.body' published.json | tr -d '\r')" == "$(tr -d '\r' < notes.md)" ]] ||
    fail "模块仓库的发布说明与源码仓库不一致"
  jq -r '.url' published.json
  if [[ "$make_latest" == true ]]; then
    sync_readme
  fi
}

case ${1:?缺少操作} in
  download) download ;;
  verify) verify ;;
  publish) publish ;;
  *) fail "未知操作 $1" ;;
esac
