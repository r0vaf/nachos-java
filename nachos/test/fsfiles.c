/* Task 1, Test 2: creat, open, read, write, close and unlink,
 * with up to 16 open files. */
#include "syscall.h"
#include "stdio.h"

#define NAME "fsfiles.dat"

char out[100], in[100];
int fails = 0;

void check(char *what, int got, int expected) {
    printf("%s: %d (expected %d) %s\n", what, got, expected,
           got == expected ? "PASS" : "FAIL");
    if (got != expected)
        fails++;
}

int main() {
    int fd, i, n, same, fds[16], count;

    /* write a file and read it back */
    for (i = 0; i < 100; i++)
        out[i] = 'A' + i % 26;
    fd = creat(NAME);
    check("creat new file", fd >= 2, 1);
    check("write 100 bytes", write(fd, out, 100), 100);
    check("close", close(fd), 0);

    fd = open(NAME);
    check("open existing file", fd >= 2, 1);
    check("read 100 bytes", read(fd, in, 100), 100);
    same = 1;
    for (i = 0; i < 100; i++)
        if (in[i] != out[i])
            same = 0;
    check("bytes read match bytes written", same, 1);
    check("read at end of file", read(fd, in, 100), 0);
    close(fd);

    /* creat on an existing file keeps its contents */
    fd = creat(NAME);
    check("creat existing file keeps data", read(fd, in, 100), 100);
    close(fd);

    /* a missing file cannot be opened */
    check("open missing file", open("fsmissing.dat"), -1);

    /* 16 descriptors: 0 and 1 are the console, so 14 more */
    count = 0;
    while ((fd = open(NAME)) != -1)
        fds[count++] = fd;
    check("files opened before open fails", count, 14);
    check("first descriptor", fds[0], 2);
    check("last descriptor", fds[count - 1], 15);
    close(5);
    check("open after close(5) reuses 5", open(NAME), 5);
    for (i = 2; i < 16; i++)
        close(i);

    /* unlink */
    check("unlink", unlink(NAME), 0);
    check("open after unlink", open(NAME), -1);
    check("unlink again", unlink(NAME), -1);

    printf("fsfiles: %d failures\n", fails);
    halt();
    return 0;
}
