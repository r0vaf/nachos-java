/* Task 2, Test 9: kernel copies across page boundaries. */
#include "syscall.h"
#include "stdio.h"

#define PAGE 1024
#define LEN 3000

char space1[LEN + 2 * PAGE];
char space2[LEN + 2 * PAGE];

int main() {
    /* start both buffers in the middle of a page */
    char *out = space1 + (PAGE - ((int) space1 % PAGE)) + PAGE / 2;
    char *in  = space2 + (PAGE - ((int) space2 % PAGE)) + PAGE / 2;
    int i, fd, wrote, got, bad = 0;

    for (i = 0; i < LEN; i++)
        out[i] = (char) (i % 251);

    fd = creat("pagecross.dat");
    wrote = write(fd, out, LEN);
    close(fd);

    fd = open("pagecross.dat");
    got = read(fd, in, LEN);
    close(fd);
    unlink("pagecross.dat");

    for (i = 0; i < LEN; i++)
        if (in[i] != out[i])
            bad++;

    printf("wrote %d, read %d, mismatches %d (expected 3000, 3000, 0)\n",
           wrote, got, bad);
    return 0;
}
