# Backend

Xuất PDF chuyển từ DOCX bằng LibreOffice headless và cần font Liberation.
Dockerfile đã cài các gói cần thiết. Khi chạy backend trực tiếp trên Debian/Ubuntu,
cài `libreoffice-writer`, `fonts-liberation` và `fontconfig` trước khi sử dụng xuất PDF.

PDF được dựng từ DOCX nhưng bố cục có thể khác đối với mẫu Word phức tạp.
