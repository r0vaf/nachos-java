#include "syscall.h"

int main(void)
{
    char *args[] = { "task3_args_child.coff", "alpha", "", "two words" };
    int status = -1;
    int pid = exec(args[0], 4, args);

    if (pid <= 0)
        return 1;
    if (join(pid, (int *) 0) != -1)
        return 2;
    /* Four aligned bytes within the signed address range, outside user memory. */
    if (join(pid, (int *) 0x7ffffffcUL) != -1)
        return 3;
    if (join(pid, &status) != 1 || status != 42)
        return 4;
    if (join(pid, &status) != -1)
        return 5;
    return 0;
}
