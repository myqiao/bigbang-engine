unit Rei_39;

interface

uses
  Windows, Messages, SysUtils, Classes, Graphics, Controls, Forms, Dialogs,
  StdCtrls, ExtCtrls, Menus;

type
  TRei40_39 = class(TForm)
    Button1: TButton;
    Button2: TButton;
    Button3: TButton;
    Button4: TButton;
    Button5: TButton;
    Timer1: TTimer;
    MainMenu1: TMainMenu;
    File1: TMenuItem;
    Open1: TMenuItem;
    Save1: TMenuItem;
    SaveAs1: TMenuItem;
    Exit1: TMenuItem;
    OpenDialog1: TOpenDialog;
    SaveDialog1: TSaveDialog;
    Open2: TMenuItem;
    Image1: TImage;
    procedure FormCreate(Sender: TObject);
    procedure FormClose(Sender: TObject; var Action: TCloseAction);
    procedure Button1MouseDown(Sender: TObject; Button: TMouseButton;
      Shift: TShiftState; X, Y: Integer);
    procedure Button2MouseDown(Sender: TObject; Button: TMouseButton;
      Shift: TShiftState; X, Y: Integer);
    procedure Button3MouseDown(Sender: TObject; Button: TMouseButton;
      Shift: TShiftState; X, Y: Integer);
    procedure Button4MouseDown(Sender: TObject; Button: TMouseButton;
      Shift: TShiftState; X, Y: Integer);
    procedure Button5Click(Sender: TObject);
    procedure Timer1Timer(Sender: TObject);
    procedure MbOff(Sender: TObject; Button: TMouseButton;
      Shift: TShiftState; X, Y: Integer);
    procedure Open1Click(Sender: TObject);
    procedure Save1Click(Sender: TObject);
    procedure SaveAs1Click(Sender: TObject);
    procedure Open2Click(Sender: TObject);
    procedure Exit1Click(Sender: TObject);
    procedure Image1MouseMove(Sender: TObject; Shift: TShiftState; X, Y: Integer);
    procedure Image1MouseDown(Sender: TObject; Button: TMouseButton;
      Shift: TShiftState; X, Y: Integer);
  private
    { Private  }
    procedure DiMap;
  public
    { Public  }
    Pnum: Byte;         //选定的图案编号
  end;

const
  Yoko = 37;            //点阵图画面的横向图案数
  Tate = 27;            //点阵图画面的纵向图案数
  GmenX = Yoko * 16;    //点阵图画面的横向点数
  GmenY = Tate * 16;    //点阵图画面的纵向点数

var
  Rei40_39: TRei40_39;
  //  定义载入用与绘制用的点阵图
  Load_Bmap: TBitmap;
  Make_Bmap: TBitmap;
  //  定义各种变量类型（Byte、TRect、string、file、数组）
  P, PX, PY: Byte;
  MapX, MapY: Byte;
  Dir, Bkey, PatOn, Esign: Byte;
  QX, QY: Byte;
  Rect_L, Rect_P, Rect_S, Rect_D: TRect;
  Bname: string;
  Mname: string;
  Fname: string;
  F: file;
  Bigmap: array[0..255, 0..255] of Byte;

implementation

uses Rei_39s;

{$R *.DFM}

procedure TRei40_39.FormCreate(Sender: TObject);
var
  Lx, Ly: Byte;
begin
  //  设定Form属性
  Rei40_39.Height := 480;
  Rei40_39.Width := 640;
  Image1.Height := GmenY;
  Image1.Width := GmenX;
  Image1.Left := 0;
  Image1.Top := 0;
  Image1.Cursor := crDrag;
  Image1.Transparent := True;
  Button1.Height := 25;
  Button1.Left := 603;
  Button1.Top := 16;
  Button1.Width := 25;
  Button2.Height := 25;
  Button2.Left := 603;
  Button2.Top := 56;
  Button2.Width := 25;
  Button3.Height := 25;
  Button3.Left := 603;
  Button3.Top := 96;
  Button3.Width := 25;
  Button4.Height := 25;
  Button4.Left := 603;
  Button4.Top := 136;
  Button4.Width := 25;
  Button5.Height := 25;
  Button5.Left := 603;
  Button5.Top := 192;
  Button5.Width := 25;
  //  载入预设图形文件
  Load_Bmap := TBitmap.Create;
  Load_Bmap.LoadFromFile(GetCurrentDir + '\ExData\Pat_Sample.bmp');
  //  储存绘制用点阵图
  Make_Bmap := TBitmap.Create;
  Make_Bmap.Width := GmenX;
  Make_Bmap.Height := GmenY;
  //  制作图案用测试数组资料
  for Ly := 0 to 255 do
    for Lx := 0 to 255 do
      Bigmap[Lx, Ly] := 14;
  //  将各种变量做初始设定
  Dir := 0;
  Bkey := 1;
  Esign := 0;
  Bname := 'Map Pats(*.bmp)|*.bmp|All(*.*)|*.*|';
  Fname := 'Map(*.map)|*.map|All(*.*)|*.*|';
  //  绘制预设点阵图
  DiMap
end;

procedure TRei40_39.Timer1Timer(Sender: TObject);
var
  Lx, Ly: Byte;
begin
  //  显示图案
  if Bkey = 1 then
  begin
    Rei40_39s.Show;
    Rei40_39s.ClientHeight := 256;
    Rei40_39s.ClientWidth := 256;
    Rei40_39s.Image1.Left := 0;
    Rei40_39s.Image1.Top := 0;
    Rei40_39s.Image1.Width := 256;
    Rei40_39s.Image1.Height := 256;
    Rei40_39s.Image1.Canvas.CopyMode := cmSrcCopy;
    Rei40_39s.Image1.Canvas.Draw(0, 0, Load_Bmap);
    Bkey := 2;
  end;
  //  各个方向的卷动
  if Dir <> 0 then
  begin
    with Make_Bmap do
      case Dir of
        //  往上移动时
        1: begin
          Rect_S := Rect(0, 0, GmenX, GmenY - 16);
          Rect_D := Rect(0, 16, GmenX, GmenY);
          Canvas.CopyRect(Rect_D, Canvas, Rect_S);
          MapY := MapY - 1;
          for Lx := 0 to (Yoko - 1) do
          begin
            P := Bigmap[((MapX + Lx) and $FF), MapY];
            PX := (P and $F) * 16;
            PY := P and $F0;
            Rect_L := Rect(PX, PY, PX + 16, PY + 16);
            Rect_D := Rect(Lx * 16, 0, Lx * 16 + 16, 16);
            Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_L);
          end;
        end;
        //  往下移动时
        2: begin
          Rect_S := Rect(0, 16, GmenX, GmenY);
          Rect_D := Rect(0, 0, GmenX, GmenY - 16);
          Canvas.CopyRect(Rect_D, Canvas, Rect_S);
          MapY := MapY + 1;
          for Lx := 0 to (Yoko - 1) do
          begin
            P := Bigmap[((MapX + Lx) and $FF), ((MapY + Tate - 1) and $FF)];
            PX := (P and $F) * 16;
            PY := P and $F0;
            Rect_L := Rect(PX, PY, PX + 16, PY + 16);
            Rect_D := Rect(Lx * 16, GmenY - 16, Lx * 16 + 16, GmenY);
            Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_L);
          end;
        end;
        //  往左移动时
        3: begin
          Rect_S := Rect(0, 0, GmenX - 16, GmenY);
          Rect_D := Rect(16, 0, GmenX, GmenY);
          Canvas.CopyRect(Rect_D, Canvas, Rect_S);
          MapX := MapX - 1;
          for Ly := 0 to (Tate - 1) do
          begin
            P := Bigmap[MapX, ((MapY + Ly) and $FF)];
            PX := (P and $F) * 16;
            PY := P and $F0;
            Rect_L := Rect(PX, PY, PX + 16, PY + 16);
            Rect_D := Rect(0, Ly * 16, 16, Ly * 16 + 16);
            Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_L);
          end;
        end;
        //  往右移动时
        4: begin
          Rect_S := Rect(16, 0, GmenX, GmenY);
          Rect_D := Rect(0, 0, GmenX - 16, GmenY);
          Canvas.CopyRect(Rect_D, Canvas, Rect_S);
          MapX := MapX + 1;
          for Ly := 0 to (Tate - 1) do
          begin
            P := Bigmap[((MapX + Yoko - 1) and $FF), ((MapY + Ly) and $FF)];
            PX := (P and $F) * 16;
            PY := P and $F0;
            Rect_L := Rect(PX, PY, PX + 16, PY + 16);
            Rect_D := Rect(GmenX - 16, Ly * 16, GmenX, Ly * 16 + 16);
            Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_L);
          end;
        end;
      end;
  end;
  Rei40_39.Canvas.Draw(0,0, Make_Bmap);
end;

procedure TRei40_39.DiMap;
var
  Lx, Ly: Byte;
begin
  //  绘制预设点阵图
  MapX := 0;
  MapY := 0;
  Make_Bmap.Canvas.CopyMode := cmSrcCopy;
  for Ly := 0 to (Tate - 1) do
    for Lx := 0 to (Yoko - 1) do
    begin
      P := Bigmap[MapX + Lx, MapY + Ly];
      PX := (P and $F) * 16;
      PY := P and $F0;
      Rect_L := Rect(PX, PY, PX + 16, PY + 16);
      Rect_D := Rect(Lx * 16, Ly * 16, Lx * 16 + 16, Ly * 16 + 16);
      Make_Bmap.Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_L);
    end;
  Rei40_39.Canvas.CopyMode := cmSrcCopy;
  Rei40_39.Canvas.Draw(0,0, Make_Bmap);
end;

procedure TRei40_39.Button1MouseDown(Sender: TObject; Button: TMouseButton;
  Shift: TShiftState; X, Y: Integer);
begin
  //  按[上]按钮时
  Dir := 1;
end;

procedure TRei40_39.Button2MouseDown(Sender: TObject; Button: TMouseButton;
  Shift: TShiftState; X, Y: Integer);
begin
  //  按[下]按钮时
  Dir := 2;
end;

procedure TRei40_39.Button3MouseDown(Sender: TObject; Button: TMouseButton;
  Shift: TShiftState; X, Y: Integer);
begin
  //  按[左]按钮时
  Dir := 3;
end;

procedure TRei40_39.Button4MouseDown(Sender: TObject; Button: TMouseButton;
  Shift: TShiftState; X, Y: Integer);
begin
  //  按[右]按钮时
  Dir := 4;
end;

procedure TRei40_39.MbOff(Sender: TObject; Button: TMouseButton;
  Shift: TShiftState; X, Y: Integer);
begin
  //  放开按钮时
  Dir := 0;
  PatOn := 0;
end;

procedure TRei40_39.Button5Click(Sender: TObject);
begin
  //  开启／关闭贴图图案子画面显示
  if Bkey = 2 then
  begin
    Rei40_39s.Hide;
    Bkey := 0;
  end
  else if Bkey = 0 then
    Bkey := 1;
end;

procedure TRei40_39.Image1MouseDown(Sender: TObject; Button: TMouseButton;
  Shift: TShiftState; X, Y: Integer);
begin
  //  编辑点阵图(主图)
  if Button = mbLeft then
  begin
    PatOn := 1;
    Rect_P := Rect((Pnum mod 16) * 16, (Pnum div 16) * 16,
      (Pnum mod 16) * 16 + 16, (Pnum div 16) * 16 + 16);
    Rect_D := Rect(X and $FFF0, Y and $FFF0, X and $FFF0 + 16, Y and $FFF0 + 16);
    Make_Bmap.Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_P);
    Rei40_39.Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_P);
    QX := MapX + X div 16;
    QY := MapY + Y div 16;
    Bigmap[QX, QY] := Pnum;
    Esign := 1;
  end
  else if Button = mbright then
  begin
    QX := MapX + X div 16;
    QY := MapY + Y div 16;
    Pnum := Bigmap[QX, QY];
  end;
end;

procedure TRei40_39.Image1MouseMove(Sender: TObject; Shift: TShiftState; X,
  Y: Integer);
var
  ZeroX, ZeroY: string;
  NowX, NowY: Byte;
begin
  //  点阵图座标的显示
  if (X < GmenX) and (Y < GmenY) then
  begin
    NowX := MapX + X div 16;
    NowY := MapY + Y div 16;
  end
  else begin
    NowX := QX;
    NowY := QY;
  end;
  ZeroX := '0';
  ZeroY := '0';
  if NowX > 99 then
    ZeroX := ''
  else if NowX < 10 then
    ZeroX := '00';
  if NowY > 99 then
    ZeroY := ''
  else if NowY < 10 then
    ZeroY := '00';
  Rei40_39.Caption := 'Map Editor  :  ( ' + ZeroX + IntToStr(NowX) +
    ' , ' + ZeroY + IntToStr(NowY) + ' )';
  //  点阵图的修改
  if (PatOn = 1) and ((QX <> NowX) or (QY <> NowY)) then
  begin
    Rect_P := Rect((Pnum mod 16) * 16, (Pnum div 16) * 16,
      (Pnum mod 16) * 16 + 16, (Pnum div 16) * 16 + 16);
    Rect_D := Rect(X and $FFF0, Y and $FFF0,
      X and $FFF0 + 16, Y and $FFF0 + 16);
    Make_Bmap.Canvas.CopyRect(Rect_D, Load_Bmap.Canvas, Rect_P);
    Rei40_39.Canvas.Draw(0, 0, Make_Bmap);
    Bigmap[NowX, NowY] := Pnum;
    QX := NowX;
    QY := NowY;
    Esign := 1;
  end;
end;

procedure TRei40_39.Open1Click(Sender: TObject);
var
  Dval: LongInt;
begin
  //  开启旧文件
  OpenDialog1.Filter := Fname;                    //用Filter来锁定文件名
  if OpenDialog1.Execute then                     //  取得文件名时
  begin
    Mname := OpenDialog1.FileName;                //取得文件名
    Fname := OpenDialog1.Filter;                  //文件Filter的指定
    AssignFile(F, OpenDialog1.FileName);          //分配至Filter变量
    Reset(F, 1);                                  //开启指定的文件
    BlockRead(F, Bigmap, SizeOf(Bigmap), Dval);   //读取记录
    CloseFile(F);                                 //关闭文件
    DiMap;
    Esign := 0;
  end;
end;

procedure TRei40_39.Save1Click(Sender: TObject);
begin
  //  储存文件
  if Mname <> '' then
  begin
    AssignFile(F, Mname);                         //分配至Filter变量
    Rewrite(F, 1);                                //开启外部文件
    BlockWrite(F, Bigmap, SizeOf(Bigmap));        //写入指定数据
    CloseFile(F);                                 //关闭文件
    Esign := 0;
  end;
end;

procedure TRei40_39.SaveAs1Click(Sender: TObject);
begin
  //  另存新文件
  SaveDialog1.Filter := Fname;                    //用Filter来锁定文件
  SaveDialog1.FileName := Mname;                  //指定文件名
  SaveDialog1.Options := [ofOverWritePrompt];     //提示是否覆盖
  if SaveDialog1.Execute then                     //  取得文件名时
  begin
    Mname := SaveDialog1.FileName;                //取得文件名
    Fname := SaveDialog1.Filter;                  //文件Filter的指定
    AssignFile(F, SaveDialog1.FileName);          //分配至Filter变量
    Rewrite(F, 1);                                //开启外部文件
    BlockWrite(F, Bigmap, SizeOf(Bigmap));        //写入指定的数据
    CloseFile(F);                                 //关闭文件
    Esign := 0;
  end;
end;

procedure TRei40_39.Open2Click(Sender: TObject);
begin
  //  开启图形文件
  OpenDialog1.Filter := Bname;                    //文件Filter的指定
  if OpenDialog1.Execute then                     //  取得文件名时
  begin
    Bname := OpenDialog1.Filter;                  //指定文件Filter
    Load_Bmap.LoadFromFile(OpenDialog1.FileName); //读取点阵图
    DiMap;
    Rei40_39s.Hide;
    Bkey := 1;
  end;
end;

procedure TRei40_39.Exit1Click(Sender: TObject);
begin
  //  结束
  If Esign <> 0 Then
    begin
      if MessageDlg('是否结束Map Editor？',
        mtConfirmation, mbYesNoCancel, 0) = mrYes then
          Close;
    end
  Else
    Close;
end;

procedure TRei40_39.FormClose(Sender: TObject; var Action: TCloseAction);
begin
  //  将载入用、绘制用的点阵图释放掉
  Load_Bmap.Free;
  Make_Bmap.Free;
end;

end.
