program Prei_03;

uses
  Forms,
  Rei_03 in 'REI_03.PAS' {Rei40_03};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_03, Rei40_03);
  Application.Run;
end.
