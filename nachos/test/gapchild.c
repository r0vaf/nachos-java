/* Task 2, Test 4 child: "wait" loops for a while, "quick" exits at once. */
#include "syscall.h"
#include "stdlib.h"

int main(int argc, char *argv[]) {
    volatile int spin;
    if (strcmp(argv[1], "wait") == 0)
        for (spin = 0; spin < 2000000; spin++)
            ;
    return 0;
}
