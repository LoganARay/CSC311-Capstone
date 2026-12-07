package edu.farmingdale.csc311capstone.Tetris;

public class TetrisPieces {
    public static int[] setStartPiece(int num, boolean[][] grid){
        int[] temp= new int[9];
        switch(num){
            case 0 -> { //o-block
                temp[0]=4; temp[1]=0;// ⬛⬜⬜⬛
                temp[2]=5; temp[3]=0;// ⬛⬜⬜⬛
                temp[4]=4; temp[5]=1;// ⬛⬛⬛⬛
                temp[6]=5; temp[7]=1;// ⬛⬛⬛⬛
                temp[8]=0;
            }
            case 1 -> { //l-block
                temp[0]=3; temp[1]=0;// ⬜⬜⬜⬛
                temp[2]=4; temp[3]=0;// ⬜⬛⬛⬛
                temp[4]=5; temp[5]=0;// ⬛⬛⬛⬛
                temp[6]=3; temp[7]=1;// ⬛⬛⬛⬛
                temp[8]=0;
            }
            case 2 -> { //j-block
                temp[0]=5; temp[1]=1;// ⬜⬜⬜⬛
                temp[2]=5; temp[3]=0;// ⬛⬛⬜⬛
                temp[4]=4; temp[5]=0;// ⬛⬛⬛⬛
                temp[6]=3; temp[7]=0;// ⬛⬛⬛⬛
                temp[8]=0;
            }
            case 3 -> { //s-block
                temp[0]=5; temp[1]=0;//  ⬛⬜⬜⬛
                temp[2]=4; temp[3]=0;//  ⬜⬜⬛⬛
                temp[4]=4; temp[5]=1;//  ⬛⬛⬛⬛
                temp[6]=3; temp[7]=1;//  ⬛⬛⬛⬛
                temp[8]=0;
            }
            case 4 -> { //z-block
                temp[0]=3; temp[1]=0;// ⬜⬜⬛⬛
                temp[2]=4; temp[3]=0;// ⬛⬜⬜⬛
                temp[4]=4; temp[5]=1;// ⬛⬛⬛⬛
                temp[6]=5; temp[7]=1;// ⬛⬛⬛⬛
                temp[8]=0;
            }
            case 5 -> { //t-block
                temp[0]=3; temp[1]=0;// ⬜⬜⬜⬛
                temp[2]=4; temp[3]=0;// ⬛⬜⬛⬛
                temp[4]=5; temp[5]=0;// ⬛⬛⬛⬛
                temp[6]=4; temp[7]=1;// ⬛⬛⬛⬛
                temp[8]=0;
            }
            case 6 -> { //i-block
                temp[0]=3; temp[1]=0;// ⬜⬜⬜⬜
                temp[2]=4; temp[3]=0;// ⬛⬛⬛⬛
                temp[4]=5; temp[5]=0;// ⬛⬛⬛⬛
                temp[6]=6; temp[7]=0;// ⬛⬛⬛⬛
                temp[8]=0;
            }

            default ->{ }
        }
        temp[1]+=4; temp[3]+=4; temp[5]+=4; temp[7]+=4;
        if(freeSpace(temp, grid, 0, 0)){
            return temp;
        }
        return new int[]{-1};
    }

    public static T_Spin helpRotateR(int[] blockCords, boolean[][] grid, int block){
        T_Spin ret= new T_Spin(blockCords, false);
        int[] temp= new int[9];
        switch(block){
            case 0->{ //o-block
                //You are too stupid to rotate idiot!
                return ret;
            }
            case 1->{ //l-block
                    switch (blockCords[8]) {
                        //⬛⬛⬛⬛
                        //⬜⬜⬜⬛
                        //⬜⬛⬛⬛
                        //⬛⬛⬛⬛
                        case 0 -> {
                            temp[0]=blockCords[0]+2; temp[1]=blockCords[1]-1;   //⬛⬜⬜⬛
                            temp[2]=blockCords[2]+1; temp[3]=blockCords[3];     //⬛⬛⬜⬛
                            temp[4]=blockCords[4]; temp[5]=blockCords[5]+1;     //⬛⬛⬜⬛
                            temp[6]=blockCords[6]+1; temp[7]=blockCords[7]-2;   //⬛⬛⬛⬛
                            temp[8]=1;
                            if(isGridOccupied(grid, temp)){
                                temp[1]--; temp[3]--; temp[5]--; temp[7]--;
                                if(isGridOccupied(grid, temp)){
                                    return ret;
                                }
                            }
                        }
                        case 1->{
                            temp[0]=blockCords[0]; temp[1]=blockCords[1]+2;     //⬛⬛⬛⬛
                            temp[2]=blockCords[2]-1; temp[3]=blockCords[3]+1;   //⬛⬛⬜⬛
                            temp[4]=blockCords[4]-2; temp[5]=blockCords[5];     //⬜⬜⬜⬛
                            temp[6]=blockCords[6]+1; temp[7]=blockCords[7]+1;   //⬛⬛⬛⬛
                            temp[8]=2;
                            temp=checkBoundRight(temp);

                        }
                        case 2->{
                            temp[0]=blockCords[0]-2; temp[1]=blockCords[1];     //⬜⬛⬛⬛
                            temp[2]=blockCords[2]-1; temp[3]=blockCords[3]-1;   //⬜⬛⬛⬛
                            temp[4]=blockCords[4]; temp[5]=blockCords[5]-2;     //⬜⬜⬛⬛
                            temp[6]=blockCords[6]-1; temp[7]=blockCords[7]+1;   //⬛⬛⬛⬛
                            temp[8]=3;
                            if(isGridOccupied(grid, temp)){
                                return ret;
                            }
                        }
                        case 3->{
                            temp[0]=blockCords[0]; temp[1]=blockCords[1]-1;     //⬛⬛⬛⬛
                            temp[2]=blockCords[2]+1; temp[3]=blockCords[3];     //⬜⬜⬜⬛
                            temp[4]=blockCords[4]+2; temp[5]=blockCords[5]+1;   //⬜⬛⬛⬛
                            temp[6]=blockCords[6]-1; temp[7]=blockCords[7];     //⬛⬛⬛⬛
                            temp[8]=0;
                            temp=checkBoundRight(temp);
                            while(isGridOccupied(grid, temp)){
                                temp[1]--; temp[3]--; temp[5]--; temp[7]--;
                            }
                        }
                        default ->{}
                    }

            }
            //⬛⬛⬛⬛
            //⬜⬜⬜⬛
            //⬛⬛⬜⬛
            //⬛⬛⬛⬛
            case 2->{//j-block
                switch(blockCords[8]){
                    case 0 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1];   //⬛⬛⬜⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3]+1;   //⬛⬛⬜⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5];   //⬛⬜⬜⬛
                        temp[6]=blockCords[6]+2; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=1;
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1]-1; //⬛⬛⬛⬛
                        temp[2]=blockCords[2]-2; temp[3]=blockCords[3];   //⬜⬛⬛⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5]+1; //⬜⬜⬜⬛
                        temp[6]=blockCords[6]; temp[7]=blockCords[7]+2;   //⬛⬛⬛⬛
                        temp[8]=2;
                        temp=checkBoundLeft(temp);
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1]-1; //⬛⬜⬜⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]-2; //⬛⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]-1;   //⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=3;
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]; temp[1]=blockCords[1]+2;   //⬛⬛⬛⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]+1; //⬜⬜⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬛⬜⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=0;
                        temp=checkBoundLeft(temp);
                    }
                    default ->{}
                }

            }
            case 3->{//s-block
                switch(blockCords[8]){
                    //⬛⬜⬜⬛
                    //⬜⬜⬛⬛
                    //⬛⬛⬛⬛
                    //⬛⬛⬛⬛
                    case 0 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1];   //⬜⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]+1; //⬜⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                        temp[8]=3;
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1];   //⬛⬜⬜⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3]-1;   //⬜⬜⬛⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5];   //⬛⬛⬛⬛
                        temp[6]=blockCords[6]-2; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=0;
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1]-1; //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬛⬜⬜⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5]-1; //⬛⬛⬜⬛
                        temp[6]=blockCords[6]+2; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=1;
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1]+1; //⬛⬛⬛⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3];   //⬛⬜⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]+1;   //⬜⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=2;
                        //horizontal s-spin (only works clockwise)
                        //⬛🔳⬛⬛⬛     ⬛⬛⬛⬛⬛      ⬛⬛⬛⬛⬛
                        //⬛🔳🔳⬛⬛     ⬛⬛🔳🔳⬛ push ⬛⬛⬛⬛⬛
                        //⬜⬜🔳⬛⬜ --> ⬜🔳🔳⬛⬜ -->  ⬜⬜🔳🔳⬜
                        //⬜⬛⬛⬜⬜     ⬜⬛⬛⬜⬜ down ⬜🔳🔳⬜⬜
                        //⬜⬜⬜⬜⬜     ⬜⬜⬜⬜⬜      ⬜⬜⬜⬜⬜
                        temp=horizontalSpinS_Z(temp, grid);
                    }
                    default ->{}
                }
            }
            case 4->{//z-block
                switch(blockCords[8]){
                    //⬛⬛⬛⬛
                    //⬜⬜⬛⬛
                    //⬛⬜⬜⬛
                    //⬛⬛⬛⬛
                    case 0 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1]-1; //⬛⬛⬜⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3];   //⬛⬜⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]-1;   //⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=3;
                        //triple z-spin (only works clockwise)
                        //⬛⬛⬛⬛⬛     ⬛⬛⬛🔳⬛     ⬛⬛⬛⬛⬛
                        //⬛🔳🔳⬛⬛     ⬛⬛🔳🔳⬛     ⬛⬛⬛⬛⬛
                        //⬜⬜🔳🔳⬛     ⬜⬜🔳⬛⬛     ⬜⬜⬛⬛⬛
                        //⬜⬜⬜⬛⬜ --> ⬜⬜⬜⬛⬜ --> ⬜⬜⬜🔳⬜
                        //⬜⬜⬛⬛⬜     ⬜⬜⬛⬛⬜     ⬜⬜🔳🔳⬜
                        //⬜⬜⬛⬜⬜     ⬜⬜⬛⬜⬜     ⬜⬜🔳⬜⬜
                        if(grid[blockCords[0]][blockCords[1]+1] && grid[temp[6]][temp[7]+1] && (temp[7]+3)<=23) {//checking to see if block space is clear for z-spin
                            if (!grid[temp[0]][temp[1] + 3] && !grid[temp[2]][temp[3] + 3] && !grid[temp[4]][temp[5] + 3] && !grid[temp[6]][temp[7] + 3]) {
                                temp[1]+=3; temp[3]+=3; temp[5]+=3; temp[7]+=3;
                            }
                        }
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1]+1; //⬛⬛⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬛⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5]+1; //⬛⬜⬜⬛
                        temp[6]=blockCords[6]+2; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=0;
                        //wallkick z-spin (only works clockwise)
                        //⬛⬛🔳⬛⬛     ⬛⬛⬛⬛⬛      ⬛⬛⬛⬛⬛
                        //⬜🔳🔳⬜⬜     ⬜🔳🔳⬜⬜ push ⬜⬛⬛⬜⬜
                        //⬜🔳⬛⬜⬜ --> ⬜⬛🔳🔳⬜ -->  ⬜🔳🔳⬜⬜
                        //⬜⬜⬛⬛⬜     ⬜⬜⬛⬛⬜ down ⬜⬜🔳🔳⬜
                        //⬜⬜⬜⬜⬜     ⬜⬜⬜⬜⬜      ⬜⬜⬜⬜⬜
                        temp=horizontalSpinS_Z(temp, grid);
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1];   //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3]+1;   //⬜⬜⬛⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5];   //⬜⬛⬛⬛
                        temp[6]=blockCords[6]-2; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                        temp[8]=1;
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1];   //⬜⬜⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]-1; //⬛⬜⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬛⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=2;
                        temp=checkBoundRight(temp);
                    }
                    default ->{}
                }
            }
            case 5->{//t-block
                switch(blockCords[8]){
                    //⬛⬛⬛⬛
                    //⬜⬜⬜⬛
                    //⬛⬜⬛⬛
                    //⬛⬛⬛⬛
                    case 0 ->{
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1]-1; //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬛⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5]+1; //⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=1;
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1]+1; //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬜⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5]-1; //⬛⬛⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=2;
                        boolean pass=true;
                        if(temp[3]+2<=23 && temp[5]+2<=23 && temp[1]+1<=23 && temp[4]-1>=0 && temp[0]+1<=9) {
                            if ((((grid[temp[2]][temp[3]+2] && grid[temp[4]][temp[5]+2]) || (temp[1] + 1) == 23)) && grid[temp[4] - 1][temp[5]] && ((temp[0] + 1) == 10) || ((grid[temp[0]][temp[1]]) && grid[temp[0]][temp[1] + 1])) {
                                for (int i = 2; i < 8; i = i + 2) {
                                    if (grid[temp[i] - 1][temp[i + 1] + 1]) {
                                        pass=false;
                                    }
                                }
                                if(pass) {
                                    temp[0]--;
                                    temp[1]++;
                                    temp[2]--;
                                    temp[3]++;
                                    temp[4]--;
                                    temp[5]++;
                                    temp[6]--;
                                    temp[7]++;
                                    ret.setT_spun(true);
                                }
                            }
                        }
                    }
                    case 2 ->{
                        //tripe t-spin
                        //⬛⬛⬛⬛⬛🔳⬛       ⬛⬛⬛⬛⬛🔳⬛         ⬛⬛⬛⬛⬛⬛⬛        ⬛⬛⬛⬛⬛⬛⬛         ⬛⬛⬛⬛⬛⬛⬛          ⬛⬛⬛⬛⬛⬛⬛       ⬛⬛⬛⬛⬛⬛⬛
                        //⬛⬜⬜⬜🔳🔳⬜       ⬛⬜⬜⬜🔳🔳🔳         ⬛⬜⬜⬜⬛🔳⬜        ⬛⬜⬜⬜🔳⬛⬜         ⬛⬜⬜⬜🔳⬛⬜          ⬛⬜⬜⬜⬛⬛⬜       ⬛⬜⬜⬜⬛⬛⬜
                        //⬛⬜⬜⬛⬛🔳⬜ turn  ⬛⬜⬜⬛⬛⬛⬜  push   ⬛⬜⬜⬛🔳🔳🔳  push  ⬛⬜⬜🔳🔳🔳⬜  turn   ⬛⬜⬜⬛🔳🔳⬜  push    ⬛⬜⬜⬛⬛⬛⬜  push ⬛⬜⬜⬛⬛⬛⬜
                        //⬛⬜⬜⬛⬜⬜⬜  -->  ⬛⬜⬜⬛⬜⬜⬜  -->    ⬛⬜⬜⬛⬜⬜⬜   -->  ⬛⬜⬜⬛⬜⬜⬜  -->    ⬛⬜⬜⬛🔳⬜⬜   -->    ⬛⬜⬜⬛🔳⬜⬜  -->  ⬛⬜⬜🔳⬜⬜⬜
                        //⬛⬜⬜⬛⬛⬜⬜       ⬛⬜⬜⬛⬛⬜⬜  down   ⬛⬜⬜⬛⬛⬜⬜  left  ⬛⬜⬜⬛⬛⬜⬜         ⬛⬜⬜⬛⬛⬜⬜ down x2  ⬛⬜⬜⬛🔳🔳⬜  left ⬛⬜⬜🔳🔳⬜⬜
                        //⬛⬜⬜⬛⬜⬜⬜       ⬛⬜⬜⬛⬜⬜⬜         ⬛⬜⬜⬛⬜⬜⬜        ⬛⬜⬜⬛⬜⬜⬜         ⬛⬜⬜⬛⬜⬜⬜          ⬛⬜⬜⬛🔳⬜⬜       ⬛⬜⬜🔳⬜⬜⬜
                        boolean regSpin=true;
                        if((blockCords[1]<=21) && blockCords[0]<=8) {
                            if ((grid[blockCords[0] + 1][blockCords[1]] && grid[blockCords[0] + 1][blockCords[1] - 1]
                                    && grid[blockCords[0]][blockCords[1] + 1] && grid[blockCords[2]][blockCords[3] + 1]
                                    && grid[blockCords[4]][blockCords[5] - 1] && !grid[blockCords[4]][blockCords[5] + 1]
                                    && !grid[blockCords[4]][blockCords[5] + 2] && !grid[blockCords[4]][blockCords[5] + 3]
                                    && !grid[blockCords[4] + 1][temp[5] + 2])) {
                                regSpin=false;
                                temp[0] = blockCords[0] - 2;
                                temp[1] = blockCords[1] + 3;
                                temp[2] = blockCords[2] - 1;
                                temp[3] = blockCords[3] + 2;
                                temp[4] = blockCords[4];
                                temp[5] = blockCords[5] + 1;
                                temp[6] = blockCords[6];
                                temp[7] = blockCords[7] + 3;
                                temp[8] = 3;
                                ret.setT_spun(true);
                            }
                        }
                        if(regSpin){
                            temp[0]=blockCords[0]-1; temp[1]=blockCords[1]+1; //⬛⬜⬛⬛
                            temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬛⬜⬜⬛
                            temp[4]=blockCords[4]+1; temp[5]=blockCords[5]-1; //⬛⬜⬛⬛
                            temp[6]=blockCords[6]+1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                            temp[8]=3;
                        }
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1]-1; //⬛⬛⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬜⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5]+1; //⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                        temp[8]=0;
                    }
                    default ->{}
                }

            }
            case 6->{//i-block
                switch(blockCords[8]){
                    //⬛⬛⬛⬛⬛
                    //⬛⬛⬛⬛⬛
                    //⬜⬜⬜⬜⬛
                    //⬛⬛⬛⬛⬛
                    //⬛⬛⬛⬛⬛
                    case 0 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1]-2; //⬛⬛⬜⬛⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]-1; //⬛⬛⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]+1; //⬛⬛⬜⬛⬛
                        temp[8]=1;                                        //⬛⬛⬛⬛⬛
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1]+2; //⬛⬛⬛⬛⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]+1; //⬛⬛⬛⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬜⬜⬜⬜
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛⬛
                        temp[8]=2;                                        //⬛⬛⬛⬛⬛
                        temp=checkBoundRight(temp);
                        temp=checkBoundRight(temp);
                        temp=checkBoundLeft(temp);
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]+2; //⬛⬛⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]+1; //⬛⬛⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬛⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]-1; //⬛⬛⬜⬛⬛
                        temp[8]=3;                                        //⬛⬛⬜⬛⬛
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]-2; //⬛⬛⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]-1; //⬛⬛⬛⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬜⬜⬜⬜⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛⬛
                        temp[8]=0;                                        //⬛⬛⬛⬛⬛
                        temp=checkBoundLeft(temp);
                        temp=checkBoundLeft(temp);
                        temp=checkBoundRight(temp);
                    }
                    default ->{}
                }
            }
        }
        temp=checkBoundLeft(temp);
        temp=checkBoundRight(temp);
        ret.setPieceCord(rotationSafety(grid, temp, blockCords));
        return ret;
    }

    public static T_Spin helpRotateL(int[] blockCords, boolean[][] grid, int block){
        T_Spin ret= new T_Spin(blockCords, false);
        int[] temp= new int[9];
        switch(block){
            case 0->{ //o-block
                //Did you really think you could turn left now? Idiot!
                return ret;
            }
            case 1->{ //l-block
                switch (blockCords[8]) {
                    //⬛⬛⬛⬛
                    //⬜⬜⬜⬛
                    //⬜⬛⬛⬛
                    //⬛⬛⬛⬛
                    case 0 -> {
                        temp[0]=blockCords[0]; temp[1]=blockCords[1]+1;     //⬜⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3];     //⬜⬛⬛⬛
                        temp[4]=blockCords[4]-2; temp[5]=blockCords[5]-1;   //⬜⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7];     //⬛⬛⬛⬛
                        temp[8]=3;
                        if(isGridOccupied(grid, temp)){
                            temp[1]--; temp[3]--; temp[5]--; temp[7]--;
                            if(isGridOccupied(grid, temp)){
                                return ret;
                            }
                        }
                    }
                    case 1->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]+1;   //⬛⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3];     //⬜⬜⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]-1;     //⬜⬛⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]+2;   //⬛⬛⬛⬛
                        temp[8]=0;
                        temp=checkBoundRight(temp);
                        while(isGridOccupied(grid, temp)){
                            temp[1]--; temp[3]--; temp[5]--; temp[7]--;
                        }
                    }
                    case 2->{
                        temp[0]=blockCords[0]; temp[1]=blockCords[1]-2;     //⬛⬜⬜⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]-1;   //⬛⬛⬜⬛
                        temp[4]=blockCords[4]+2; temp[5]=blockCords[5];     //⬛⬛⬜⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]-1;   //⬛⬛⬛⬛
                        temp[8]=1;
                        if(isGridOccupied(grid, temp)){
                            return ret;
                        }
                    }
                    case 3->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1];     //⬛⬛⬛⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]+1;   //⬛⬛⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]+2;     //⬜⬜⬜⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]-1;   //⬛⬛⬛⬛
                        temp[8]=2;
                    }
                    default ->{}
                }

            }
            //⬛⬛⬛⬛
            //⬜⬜⬜⬛
            //⬛⬛⬜⬛
            //⬛⬛⬛⬛
            case 2->{//j-block
                switch(blockCords[8]){
                    case 0 ->{
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]-1; //⬛⬜⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]+1; //⬛⬜⬛⬛
                        temp[0]=blockCords[0]; temp[1]=blockCords[1]-2;   //⬛⬛⬛⬛
                        temp[8]=3;
                    }
                    case 1 ->{
                        temp[2]=blockCords[2]; temp[3]=blockCords[3]-1;   //⬛⬛⬛⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5];   //⬜⬜⬜⬛
                        temp[6]=blockCords[6]-2; temp[7]=blockCords[7]+1; //⬛⬛⬜⬛
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1];   //⬛⬛⬛⬛
                        temp[8]=0;
                        temp=checkBoundLeft(temp);
                    }
                    case 2 ->{
                        temp[2]=blockCords[2]+2; temp[3]=blockCords[3];   //⬛⬛⬜⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5]-1; //⬛⬛⬜⬛
                        temp[6]=blockCords[6]; temp[7]=blockCords[7]-2;   //⬛⬜⬜⬛
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1]+1; //⬛⬛⬛⬛
                        temp[8]=1;
                    }
                    case 3 ->{
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]+2; //⬛⬛⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]+1;   //⬜⬛⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7];   //⬜⬜⬜⬛
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]+1; //⬛⬛⬛⬛
                        temp[8]=2;
                    }
                    default ->{}
                }

            }
            case 3->{//s-block
                switch(blockCords[8]){
                    //⬛⬜⬜⬛
                    //⬜⬜⬛⬛
                    //⬛⬛⬛⬛
                    //⬛⬛⬛⬛
                    case 0 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1];   //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3]+1;   //⬛⬜⬜⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5];   //⬛⬛⬜⬛
                        temp[6]=blockCords[6]+2; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                        temp[8]=1;
                        // triple s-spin (only works counterclockwise)
                        //set to first spin off spawn to entice quicker gameplay
                        //⬛⬛🔳🔳⬛     ⬛⬛🔳⬛⬛     ⬛⬛⬛⬛⬛
                        //⬛🔳🔳⬜⬜     ⬛⬛🔳🔳⬜     ⬛⬛⬛⬜⬜
                        //⬜⬛⬜⬜⬜ --> ⬜⬛⬜🔳⬜ --> ⬜🔳⬜⬜⬜
                        //⬜⬛⬛⬜⬜     ⬜⬛⬛⬜⬜     ⬜🔳🔳⬜⬜
                        //⬜⬜⬛⬜⬜     ⬜⬜⬛⬜⬜     ⬜⬜🔳⬜⬜
                        if(grid[blockCords[0]][blockCords[1]+1] && (temp[7]+2)<=23 && temp[0]>0) {//checking to see if block space is clear for z-spin
                            if (!grid[temp[0]-1][temp[1] + 2] && !grid[temp[2]-1][temp[3] + 2] && !grid[temp[4]-1][temp[5] + 2] && !grid[temp[6]-1][temp[7] + 2]) {
                                temp[0]--; temp[1]+=2;
                                temp[2]--; temp[3]+=2;
                                temp[4]--; temp[5]+=2;
                                temp[6]--; temp[7]+=2;
                            }
                        }
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1]+1; //⬛⬛⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬛⬜⬜⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5]+1; //⬜⬜⬛⬛
                        temp[6]=blockCords[6]-2; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=2;
                        //s wall kick (only works counterclockwise)
                        //⬛⬛🔳⬛⬛     ⬛⬛⬛⬛⬛      ⬛⬛⬛⬛⬛
                        //⬜⬜🔳🔳⬜     ⬜⬜🔳🔳⬜ push ⬜⬜⬛⬛⬜
                        //⬜⬜⬛🔳⬜ --> ⬜🔳🔳⬛⬜ -->  ⬜⬜🔳🔳⬜
                        //⬜⬛⬛⬜⬜     ⬜⬛⬛⬜⬜ down ⬜🔳🔳⬜⬜
                        //⬜⬜⬜⬜⬜     ⬜⬜⬜⬜⬜      ⬜⬜⬜⬜⬜
                        temp=horizontalSpinS_Z(temp, grid);
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]-1; //⬜⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3];   //⬜⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]-1;   //⬛⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=3;
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1];   //⬛⬜⬜⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]-1; //⬜⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬛⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=0;
                        temp=checkBoundRight(temp);
                    }
                    default ->{}
                }
            }
            case 4->{//z-block
                switch(blockCords[8]){
                    //⬛⬛⬛⬛
                    //⬜⬜⬛⬛
                    //⬛⬜⬜⬛
                    //⬛⬛⬛⬛
                    case 0 ->{
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1]-1; //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬛⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5]-1; //⬜⬛⬛⬛
                        temp[6]=blockCords[6]-2; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=1;
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1];   //⬜⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3]-1;   //⬛⬜⬜⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5];   //⬛⬛⬛⬛
                        temp[6]=blockCords[6]+2; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=2;
                        temp=checkBoundRight(temp);
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1];   //⬛⬛⬜⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]+1; //⬛⬜⬜⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                        temp[8]=3;
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]+1; //⬛⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3];   //⬜⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5]+1;   //⬛⬜⬜⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7];   //⬛⬛⬛⬛
                        temp[8]=0;
                        //horizontal z-spin (only works counterclockwise)
                        //⬛⬛⬛🔳⬛     ⬛⬛⬛⬛⬛      ⬛⬛⬛⬛⬛
                        //⬛⬛🔳🔳⬛     ⬛🔳🔳⬛⬛ push ⬛⬛⬛⬛⬛
                        //⬜⬛🔳⬜⬜ --> ⬜⬛🔳🔳⬜ -->  ⬜🔳🔳⬜⬜
                        //⬜⬜⬛⬛⬜     ⬜⬜⬛⬛⬜ down ⬜⬜🔳🔳⬜
                        //⬜⬜⬜⬜⬜     ⬜⬜⬜⬜⬜      ⬜⬜⬜⬜⬜
                        temp=horizontalSpinS_Z(temp, grid);
                    }
                    default ->{}
                }
            }
            case 5->{//t-block
                switch(blockCords[8]){//May god have mercy on your soul t-spin is not for the weak
                    //⬛⬛⬛⬛⬛⬛⬜⬜⬜⬛⬛⬜
                    //⬜⬜⬜⬛⬛⬛⬜⬜⬛⬛⬛⬜
                    //⬛⬜⬛⬛⬛⬛⬜⬜⬛⬜⬜⬜
                    //⬛⬛⬛⬛⬛⬛⬜⬜⬛⬛⬜⬜
                    case 0 ->{ //⬛⬜⬜⬛⬜⬜⬜
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1]+1; //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬛⬜⬜⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5]-1; //⬛⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=3;
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1]+1; //⬛⬛⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬜⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5]-1; //⬛⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                        temp[8]=0;
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]-1; temp[1]=blockCords[1]-1; //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬛⬛
                        temp[4]=blockCords[4]+1; temp[5]=blockCords[5]+1; //⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛
                        temp[8]=1;
                        //tripe t-spin
                        //⬛⬛⬛⬛⬜⬜⬜       ⬛⬛⬛⬛⬜⬜⬜         ⬛⬛⬛⬛⬜⬜⬜
                        //⬛⬛🔳⬜⬜⬜⬜       ⬛⬛🔳⬜⬜⬜⬜         ⬛⬛⬛⬜⬜⬜⬜
                        //⬛🔳🔳🔳⬜⬜⬜ turn  ⬛🔳🔳⬛⬜⬜⬜  push   ⬛⬛⬛⬛⬜⬜⬜
                        //⬜⬜⬜⬛⬜⬜⬜  -->  ⬜⬜🔳⬛⬜⬜⬜  -->    ⬜⬜⬜🔳⬜⬜⬜
                        //⬜⬜⬛⬛⬜⬜⬜       ⬜⬜⬛⬛⬜⬜⬜  down   ⬜⬜🔳🔳⬜⬜⬜
                        //⬜⬜⬜⬛⬜⬜⬜       ⬜⬜⬜⬛⬜⬜⬜         ⬜⬜⬜🔳⬜⬜⬜
                        if((temp[5]<=21) && blockCords[4]>=1) {
//                            System.out.println(grid[temp[4]][temp[5]]);
//                            System.out.println(!grid[temp[4] + 1][temp[5]]);
//                            System.out.println(!grid[temp[4] + 1][temp[5] + 1]);
//                            System.out.println(!grid[temp[4] + 1][temp[5] + 2]);
//                            System.out.println(!grid[temp[4]][temp[5] + 1]);
                            if (grid[temp[4]][temp[5]] && !grid[temp[4] + 1][temp[5]] && !grid[temp[4] + 1][temp[5] + 1] && !grid[temp[4] + 1][temp[5] + 2] && !grid[temp[4]][temp[5] + 1]) {
                                temp[0]++;
                                temp[1]+=2;
                                temp[2]++;
                                temp[3]+= 2;
                                temp[4]++;
                                temp[5]+= 2;
                                temp[6]++;
                                temp[7]+= 2;
                                ret.setT_spun(true);
                            }
                        }
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]+1; temp[1]=blockCords[1]-1; //⬛⬜⬛⬛
                        temp[2]=blockCords[2]; temp[3]=blockCords[3];     //⬜⬜⬜⬛
                        temp[4]=blockCords[4]-1; temp[5]=blockCords[5]+1; //⬛⬛⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛
                        temp[8]=2;
                        if((blockCords[4]-1)==-1 &&  grid[blockCords[6]+1][blockCords[7]]){
                            temp[0]++; temp[2]++; temp[4]++; temp[6]++;
                            temp[1]++; temp[3]++; temp[5]++; temp[7]++;
                            ret.setT_spun(true);
                        }
                        else if(grid[blockCords[0]-1][blockCords[1]] && grid[blockCords[2]-1][blockCords[3]] && grid[blockCords[4]-1][blockCords[5]] && grid[blockCords[6]+1][blockCords[7]]){
                            temp[0]++; temp[2]++; temp[4]++; temp[6]++;
                            temp[1]++; temp[3]++; temp[5]++; temp[7]++;
                            ret.setT_spun(true);
                        }
                    }
                    default ->{}
                }

            }
            case 6->{//i-block
                switch(blockCords[8]){
                    //⬛⬛⬛⬛⬛
                    //⬛⬛⬛⬛⬛
                    //⬜⬜⬜⬜⬛
                    //⬛⬛⬛⬛⬛
                    //⬛⬛⬛⬛⬛
                    case 0 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1]+2; //⬛⬛⬛⬛⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]+1; //⬛⬛⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬛⬜⬛⬛
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]-1; //⬛⬛⬜⬛⬛
                        temp[8]=3;                                        //⬛⬛⬜⬛⬛
                    }
                    case 1 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]+2; //⬛⬛⬛⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]+1; //⬛⬛⬛⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬜⬜⬜⬜⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]-1; //⬛⬛⬛⬛⬛
                        temp[8]=0;                                        //⬛⬛⬛⬛⬛
                        temp=checkBoundLeft(temp);
                        temp=checkBoundLeft(temp);
                        temp=checkBoundRight(temp);
                    }
                    case 2 ->{
                        temp[0]=blockCords[0]-2; temp[1]=blockCords[1]-2; //⬛⬛⬜⬛⬛
                        temp[2]=blockCords[2]-1; temp[3]=blockCords[3]-1; //⬛⬛⬜⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬛⬜⬛⬛
                        temp[6]=blockCords[6]+1; temp[7]=blockCords[7]+1; //⬛⬛⬜⬛⬛
                        temp[8]=1;                                        //⬛⬛⬛⬛⬛
                    }
                    case 3 ->{
                        temp[0]=blockCords[0]+2; temp[1]=blockCords[1]-2; //⬛⬛⬛⬛⬛
                        temp[2]=blockCords[2]+1; temp[3]=blockCords[3]-1; //⬛⬛⬛⬛⬛
                        temp[4]=blockCords[4]; temp[5]=blockCords[5];     //⬛⬜⬜⬜⬜
                        temp[6]=blockCords[6]-1; temp[7]=blockCords[7]+1; //⬛⬛⬛⬛⬛
                        temp[8]=2;                                        //⬛⬛⬛⬛⬛
                        temp=checkBoundRight(temp);
                        temp=checkBoundRight(temp);
                        temp=checkBoundLeft(temp);
                    }
                    default ->{}
                }
            }
        }
        temp=checkBoundLeft(temp);
        temp=checkBoundRight(temp);
        ret.setPieceCord(rotationSafety(grid, temp, blockCords));
        return ret;

    }

    public static boolean isGridOccupied(boolean[][] grid, int[] temp){
        for(int i=0; i<8; i=i+2){
            if(grid[temp[i]][temp[i+1]]){
                return true;
            }
        }
        return false;
    }

    public static int[] checkBoundRight(int[] temp) {
        for (int i = 0; i < 8; i = i + 2) {
            if (temp[i] > 9) {
                temp[0]--;
                temp[2]--;
                temp[4]--;
                temp[6]--;
            }
        }
        return temp;
    }
    public static int[] checkBoundLeft(int[] temp) {
        for (int i = 0; i < 8; i = i + 2) {
            if (temp[i] < 0) {
                temp[0]++;
                temp[2]++;
                temp[4]++;
                temp[6]++;
            }
        }
        return temp;
    }

    public static int[] lookingForOuts(boolean[][] grid, int[] temp, int[] og){
        if(!(temp[0]>=8 || temp[2]>=8 || temp[4]>=8 || temp[6]>=8)) {
            if (grid[temp[0] + 1][temp[1]] && grid[temp[2] + 1][temp[3]] && grid[temp[4] + 1][temp[5]] && grid[temp[6] + 1][temp[7]]) {
                temp[0]++; temp[2]++; temp[4]++; temp[6]++;
                return temp;
            }
        }
        if(!(temp[0]<=1 || temp[2]<=1 || temp[4]<=1 || temp[6]<=1)) {
            if (grid[temp[0] - 1][temp[1]] && grid[temp[2] - 1][temp[3]] && grid[temp[4] - 1][temp[5]] && grid[temp[6] - 1][temp[7]]) {
                temp[0]--; temp[2]--; temp[4]--; temp[6]--;
                return temp;
            }
        }
        if (grid[temp[0]][temp[1] - 1] && grid[temp[2]][temp[3] - 1] && grid[temp[4]][temp[5] - 1] && grid[temp[6]][temp[7] - 1]) {
            temp[1]--; temp[3]--; temp[5]--; temp[7]--;
            return temp;
        }
        if(!(temp[1]>=22 || temp[3]>=22 || temp[5]>=22 || temp[7]>=22)) {
            if (!grid[temp[0]][temp[1] + 1] && !grid[temp[2]][temp[3] + 1] && !grid[temp[4]][temp[5] + 1] && !grid[temp[6]][temp[7] + 1]) {
                temp[1]++; temp[3]++; temp[5]++; temp[7]++;
                return temp;
            }
        }
        return temp;
    }
    public static int[] rotationSafety(boolean[][] grid, int[] temp, int[] og){
//        int[] temp2=temp;
//        if(isGridOccupied(grid, temp2)){
//            for(int i=0; i<3; i++){
//                temp2[1]--; temp2[3]--; temp2[5]--; temp2[7]--;
//                if(!isGridOccupied(grid, temp2)){
//                    return temp;
//                }
//            }
//            temp2=temp;
//            temp2[0]--; temp2[2]--; temp2[4]--; temp2[6]--;
//            if(!isGridOccupied(grid, temp2)){
//                return temp;
//            }
//            temp2=temp;
//            temp2[0]++; temp2[2]++; temp2[4]++; temp2[6]++;
//            if(!isGridOccupied(grid, temp2)){
//                return temp;
//            }
//        }
//        return temp2;
        if(freeSpace(temp, grid, 0, 0)){
            og= temp;
        }
        else if(freeSpace(temp, grid, 1, 0)){
            temp[0]++; temp[2]++; temp[4]++; temp[6]++;
            og=temp;
        }
        else if(freeSpace(temp, grid, -1, 0)){
            temp[0]--; temp[2]--; temp[4]--; temp[6]--;
            og=temp;
        }
        else if(freeSpace(temp, grid, 0, -1)){
            temp[1]--; temp[3]--; temp[5]--; temp[7]--;
            og=temp;
        }
        else if(freeSpace(temp, grid, 0, -2)){
            temp[1]--; temp[3]--; temp[5]--; temp[7]--;
            temp[1]--; temp[3]--; temp[5]--; temp[7]--;
            og=temp;
        }
        return og;
    }

    public static boolean freeSpace(int[] temp, boolean[][] grid, int x, int y){
        for(int i=0; i<7; i+=2){
            if(!((temp[i]+x)>=0) || !((temp[i]+x)<=9) || !((temp[i+1]+y)>=0) || !((temp[i+1]+y)<=23) || grid[temp[i]+x][temp[i+1]+y]){//if any block has a collision and in bounds
                return false;
            }
        }
        return true;
    }

    public static int[] safetyBound(int[] temp2, int axis, int inc){
        temp2[axis]=temp2[axis]+inc; temp2[axis+2]=temp2[axis+2]+inc; temp2[axis+4]=temp2[axis+4]+inc; temp2[axis+6]=temp2[axis+6]+inc;
        return temp2;
    }

    //
    public static int[] levelOneTSpin(int[] temp, boolean[][] grid){
        if(temp[3]+2<=23 && temp[5]+2<=23 && temp[1]+1<=23 && temp[4]-1>=0 && temp[0]+1<=9) {
            if ((((grid[temp[2]][temp[3]+2] && grid[temp[4]][temp[5]+2]) || (temp[1] + 1) == 23)) && grid[temp[4] - 1][temp[5]] && ((temp[0] + 1) == 10) || ((grid[temp[0]][temp[1]]) && grid[temp[0]][temp[1] + 1])) {
                for (int i = 2; i < 8; i = i + 2) {
                    if (grid[temp[i] - 1][temp[i + 1] + 1]) {
                        return temp;
                    }
                }
                temp[0]--;
                temp[1]++;
                temp[2]--;
                temp[3]++;
                temp[4]--;
                temp[5]++;
                temp[6]--;
                temp[7]++;
            }
        }
        return temp;
    }

    public static int[] horizontalSpinS_Z(int[] temp, boolean[][] grid){
        if(grid[temp[6]][temp[7]] && temp[5]<23){//checking to see if block space is clear for z-spin
            if (!grid[temp[0]][temp[1] + 1] && !grid[temp[2]][temp[3] + 1] && !grid[temp[4]][temp[5] + 1] && !grid[temp[6]][temp[7] + 1]) {
                temp[1]++; temp[3]++;temp[5]++; temp[7]++;
            }
        }
        return temp;
    }
}


