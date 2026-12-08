/* Task 2, Test 8: read-only pages protected. */
#include "syscall.h"
#include "stdio.h"

int main() {
    char *args[] = { "rochild.coff" };
    int status;
    int pid = exec("rochild.coff", 1, args);
    int result = join(pid, &status);
    printf("join returned %d (expected 0: child killed)\n", result);
    printf("parent still running\n");
    return 0;
}
