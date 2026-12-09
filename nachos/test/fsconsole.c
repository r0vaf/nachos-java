/* Task 1, Test 1: file descriptors 0 and 1 are the console at start. */
#include "syscall.h"
#include "stdio.h"

int main() {
    char c;
    int n;

    /* nothing is opened: fd 1 must already be the console */
    n = write(1, "Hello\n", 6);
    printf("write(1, \"Hello\\n\", 6) returned %d\n", n);

    printf("Type characters; they are echoed until q is typed.\n");
    do {
        n = read(0, &c, 1);         /* returns 0 when nothing is typed yet */
        if (n == 1)
            write(1, &c, 1);
    } while (n != 1 || c != 'q');

    printf("\nconsole test done\n");
    halt();
    return 0;
}
