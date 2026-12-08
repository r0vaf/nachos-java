/* Task 2, Test 10: bad user addresses do not crash the kernel. */
#include "syscall.h"
#include "stdio.h"

char buf[16];

int main() {
    int fd;

    fd = creat("badaddr.dat");
    write(fd, "0123456789", 10);
    close(fd);
    fd = open("badaddr.dat");

    printf("write, address 0x7FFFFFFF: %d\n", write(1, (char *) 0x7FFFFFFF, 10));
    printf("write, negative address:   %d\n", write(1, (char *) -1000, 10));
    printf("write, negative size:      %d\n", write(1, buf, -1));
    printf("read,  address 0x7FFFFFFF: %d\n", read(fd, (char *) 0x7FFFFFFF, 10));
    printf("read,  negative address:   %d\n", read(fd, (char *) -1000, 10));
    printf("read,  negative size:      %d\n", read(fd, buf, -1));

    close(fd);
    unlink("badaddr.dat");
    printf("program still running\n");
    return 0;
}
