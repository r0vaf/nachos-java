#include "stdlib.h"

int main(int argc, char *argv[])
{
    if (argc != 4 || argv == 0)
        return 1;
    if (argv[0] == 0 || strcmp(argv[0], "task3_args_child.coff") != 0)
        return 2;
    if (argv[1] == 0 || strcmp(argv[1], "alpha") != 0)
        return 3;
    if (argv[2] == 0 || argv[2][0] != '\0')
        return 4;
    if (argv[3] == 0 || strcmp(argv[3], "two words") != 0)
        return 5;
    return 42;
}
