/* Child for Task 1, Test 4: its halt() must be ignored. */
#include "syscall.h"
#include "stdio.h"

int main() {
    halt();
    printf("child: halt() was ignored, PASS\n");
    exit(0);
    return 0;
}
