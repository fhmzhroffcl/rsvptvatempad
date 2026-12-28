#pragma once
#include <string_view>
namespace FsHelpers {
bool hasTxtExtension(std::string_view path);
bool hasMarkdownExtension(std::string_view path);
bool hasEpubExtension(std::string_view path);
}
