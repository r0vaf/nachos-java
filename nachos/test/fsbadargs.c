/* Task 1, Test 3: bad arguments return -1 and do not crash the kernel. */
#include "syscall.h"
#include "stdio.h"

char buf[16];
char longname[300];
int fails = 0;

void check(char *what, int got) {
    printf("%s: %d %s\n", what, got, got == -1 ? "PASS" : "FAIL");
    if (got != -1)
        fails++;
}

int main() {
    int fd, closed, i;

    fd = creat("fsbadargs.dat");
    write(fd, "0123456789", 10);
    close(fd);
    fd = open("fsbadargs.dat");
    closed = open("fsbadargs.dat");
    close(closed);

    /* bad file names */
    check("open, address 0x7FFFFFFF", open((char *) 0x7FFFFFFF));
    check("open, negative address", open((char *) -4));
    for (i = 0; i < 299; i++)
        longname[i] = 'a';
    longname[299] = 0;                      /* 299 characters: too long */
    check("creat, name over 256 bytes", creat(longname));
    check("unlink, bad address", unlink((char *) 0x7FFFFFFF));

    /* bad descriptors */
    check("read, fd -1", read(-1, buf, 10));
    check("write, fd 99", write(99, buf, 10));
    check("read, closed fd", read(closed, buf, 10));
    check("write, closed fd", write(closed, buf, 10));
    check("close, fd 16", close(16));
    check("close, closed fd", close(closed));

    /* bad counts */
    check("write, negative count", write(1, buf, -1));
    check("read, negative count", read(fd, buf, -5));
    check("write, huge count", write(1, buf, 0x7FFFFFFF));
    check("read, huge count", read(fd, buf, 0x7FFFFFFF));

    /* bad buffers */
    check("write, buffer 0x7FFFFFF0", write(1, (char *) 0x7FFFFFF0, 10));
    /* each read below uses a fresh descriptor, so there is data to read */
    close(fd);
    fd = open("fsbadargs.dat");
    check("read, negative buffer", read(fd, (char *) -1, 10));
    close(fd);
    fd = open("fsbadargs.dat");
    check("read into read-only code", read(fd, (char *) main, 10));

    close(fd);
    unlink("fsbadargs.dat");
    printf("fsbadargs: %d failures, program still running\n", fails);
    halt();
    return 0;
}
