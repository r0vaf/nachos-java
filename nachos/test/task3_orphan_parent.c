#include "syscall.h"

int main(void)
{
    if (exec("task3_orphan_child.coff", 0, (char **) 0) <= 0)
        return 1;

    /* Return immediately. The Nachos C startup code calls exit(0). */
    return 0;
}
