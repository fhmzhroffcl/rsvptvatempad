#pragma once
#include <string>
#include <vector>

struct RecentBook {
  std::string path;
  std::string title;
  std::string author;
  std::string coverBmpPath;
};

class RecentBooksStore {
 public:
  std::vector<RecentBook> books;
  const std::vector<RecentBook>& getBooks() const { return books; }
};

extern RecentBooksStore RECENT_BOOKS;
